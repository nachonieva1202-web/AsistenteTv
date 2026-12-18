package com.asistentetv.tele;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Apps instaladas que se pueden abrir desde el inicio de la tele. */
final class Apps {
    private Apps() {}

    static final class App {
        final String etiqueta;
        final String paquete;

        App(String etiqueta, String paquete) {
            this.etiqueta = etiqueta;
            this.paquete = paquete;
        }
    }

    static List<App> listar(Context c) {
        PackageManager pm = c.getPackageManager();
        List<App> out = new ArrayList<App>();
        Set<String> vistos = new HashSet<String>();
        String[] categorias = {Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER};
        for (String cat : categorias) {
            Intent i = new Intent(Intent.ACTION_MAIN).addCategory(cat);
            List<ResolveInfo> l = pm.queryIntentActivities(i, 0);
            for (ResolveInfo r : l) {
                String pkg = r.activityInfo.packageName;
                if (pkg.equals(c.getPackageName()) || !vistos.add(pkg)) continue;
                CharSequence label = r.loadLabel(pm);
                out.add(new App(label == null ? pkg : label.toString(), pkg));
            }
        }
        return out;
    }

    static Intent intentDe(Context c, String paquete) {
        PackageManager pm = c.getPackageManager();
        Intent i = pm.getLeanbackLaunchIntentForPackage(paquete);
        if (i == null) i = pm.getLaunchIntentForPackage(paquete);
        if (i != null) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return i;
    }

    static String etiquetaDe(Context c, String paquete) {
        try {
            PackageManager pm = c.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(paquete, 0)).toString();
        } catch (Exception e) {
            return paquete;
        }
    }
}
