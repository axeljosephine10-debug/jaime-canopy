package com.mygame.ios;

import com.mygame.Main;
import com.jme3.app.Application;
import com.jme3.app.IosApplicationLauncher;

public final class IosLauncher extends IosApplicationLauncher {
    @Override
    protected Application createApplication() {
        return new Main();
    }
}
