package com.sidra.mobile.features.home;

import android.content.Context;
import android.view.View;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.designsystem.buttons.SidraGlassButton;
import com.sidra.mobile.designsystem.cards.SidraHeroCard;
import com.sidra.mobile.designsystem.theme.SidraTheme;

public final class OfflineCard {
    public static View create(Context ctx, AppController app, boolean needsAuth) {
        SidraTheme theme = app.theme();
        SidraHeroCard card = new SidraHeroCard(
            ctx, theme, "television",
            needsAuth ? theme.t("يلزم الاقتران", "Pairing Required") : theme.t("التلفزيون غير متصل", "TV Not Connected"),
            needsAuth
                ? theme.t("أدخل رمز الاقتران الظاهر على التلفزيون للمتابعة.", "Enter the 4-digit pairing PIN shown on your TV.")
                : theme.t("تأكد أن التلفزيون يعمل على نفس الشبكة أو أعد الاتصال.", "Make sure your TV is on the same Wi-Fi network.")
        );
        SidraGlassButton btn = new SidraGlassButton(
            ctx, theme,
            needsAuth ? theme.t("إدخال الرمز", "Enter PIN") : theme.t("اتصال بتلفزيون", "Connect TV"),
            "television", true
        );
        btn.setOnClickListener(v -> app.openOnboarding(needsAuth));
        card.addAction(btn, 16);
        return card;
    }
}
