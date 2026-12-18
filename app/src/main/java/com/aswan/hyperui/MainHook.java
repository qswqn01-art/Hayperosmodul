package com.aswan.hyperui;

import android.content.res.Resources;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    private static final int BLUR_RADIUS_PX = 120;
    private static final int TILE_RADIUS_DP = 22;
    private static final int TILE_ACTIVE   = 0xFF3482FF;
    private static final int TILE_INACTIVE = 0x38FFFFFF;

    private static final String TAG = "[HyperUI] ";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (!"com.android.systemui".equals(lp.packageName)) return;
        hookBlur(lp);
        hookTiles(lp);
    }

    private void hookBlur(XC_LoadPackage.LoadPackageParam lp) {
        try {
            Class<?> blur = XposedHelpers.findClass(
                    "com.android.systemui.statusbar.BlurUtils", lp.classLoader);
            XposedBridge.hookAllMethods(blur, "applyBlur", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam p) {
                    if (p.args.length >= 2 && p.args[1] instanceof Integer) {
                        int r = (Integer) p.args[1];
                        if (r > 0) p.args[1] = Math.max(r, BLUR_RADIUS_PX);
                    }
                }
            });
            XposedBridge.log(TAG + "BlurUtils.applyBlur di-hook");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "gagal hook blur: " + t);
        }
    }

    private void hookTiles(XC_LoadPackage.LoadPackageParam lp) {
        try {
            Class<?> tile = XposedHelpers.findClass(
                    "com.android.systemui.qs.tileimpl.QSTileViewImpl", lp.classLoader);
            XposedBridge.hookAllMethods(tile, "handleStateChanged", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam p) {
                    try {
                        View v = (View) p.thisObject;
                        int state = 1;
                        if (p.args.length > 0 && p.args[0] != null) {
                            state = XposedHelpers.getIntField(p.args[0], "state");
                        }
                        float d = Resources.getSystem().getDisplayMetrics().density;
                        GradientDrawable g = new GradientDrawable();
                        g.setCornerRadius(TILE_RADIUS_DP * d);
                        g.setColor(state == 2 ? TILE_ACTIVE : TILE_INACTIVE);
                        v.setBackground(g);
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + "tile: " + t);
                    }
                }
            });
            XposedBridge.log(TAG + "QSTileViewImpl di-hook");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "gagal hook tile: " + t);
        }
    }
}
