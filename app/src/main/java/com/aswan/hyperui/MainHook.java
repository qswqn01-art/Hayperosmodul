package com.aswan.hyperui;

import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    private static final int BLUR_RADIUS_PX = 150;
    private static final int TILE_RADIUS_DP = 26;
    private static final int NOTIF_ALPHA = 140;
    private static final float SCRIM_MAX = 0.45f;

    private static final String TAG = "[HyperUI] ";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (!"com.android.systemui".equals(lp.packageName)) return;
        hookBlur(lp);
        hookScrim(lp);
        hookNotif(lp);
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
            XposedBridge.log(TAG + "blur OK");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "gagal blur: " + t);
        }
    }

    private void hookScrim(XC_LoadPackage.LoadPackageParam lp) {
        try {
            Class<?> scrim = XposedHelpers.findClass(
                    "com.android.systemui.scrim.ScrimView", lp.classLoader);
            XposedBridge.hookAllMethods(scrim, "setViewAlpha", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam p) {
                    if (p.args.length > 0 && p.args[0] instanceof Float) {
                        float a = (Float) p.args[0];
                        if (a > SCRIM_MAX) p.args[0] = SCRIM_MAX;
                    }
                }
            });
            XposedBridge.log(TAG + "scrim OK");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "gagal scrim: " + t);
        }
    }

    private void hookNotif(XC_LoadPackage.LoadPackageParam lp) {
        try {
            Class<?> bg = XposedHelpers.findClass(
                    "com.android.systemui.statusbar.notification.row.NotificationBackgroundView",
                    lp.classLoader);
            XC_MethodHook h = new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam p) {
                    try {
                        Object d = XposedHelpers.getObjectField(p.thisObject, "mBackground");
                        if (d instanceof Drawable) ((Drawable) d).setAlpha(NOTIF_ALPHA);
                    } catch (Throwable ignored) {}
                }
            };
            XposedBridge.hookAllMethods(bg, "setTint", h);
            XposedBridge.hookAllMethods(bg, "setCustomBackground", h);
            XposedBridge.log(TAG + "notif OK");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "gagal notif: " + t);
        }
    }

    private GradientDrawable glass(float d, boolean active) {
        int[] colors = active
                ? new int[]{0xCC4A90FF, 0x993482FF}
                : new int[]{0x45FFFFFF, 0x14FFFFFF};
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, colors);
        g.setCornerRadius(TILE_RADIUS_DP * d);
        g.setStroke(Math.max(1, (int) (1.2f * d)), active ? 0x99FFFFFF : 0x66FFFFFF);
        return g;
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
                        v.setBackground(glass(d, state == 2));
                        try {
                            Object icon = XposedHelpers.getObjectField(v, "icon");
                            if (icon instanceof View) ((View) icon).setBackground(null);
                        } catch (Throwable ignored) {}
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + "tile: " + t);
                    }
                }
            });
            XposedBridge.log(TAG + "tile OK");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "gagal tile: " + t);
        }
    }
}
