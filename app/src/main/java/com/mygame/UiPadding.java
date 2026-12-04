package com.mygame;

import com.simsilica.lemur.Insets3f;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.Panel;
import com.simsilica.lemur.core.GuiControl;

/**
 * Put the background outside the content insets rather than shrinking it with them.
 */
final class UiPadding {
    private UiPadding() {
    }

    static void apply(Panel panel, float top, float left, float bottom, float right) {
        GuiControl control = panel.getControl(GuiControl.class);
        if (panel instanceof Label)
            control.setLayerOrder("background", "border", "insets", "icon", "shadowText", "text");
        else control.setLayerOrder("background", "border", "insets");
        panel.setInsets(new Insets3f(top, left, bottom, right));
    }
}
