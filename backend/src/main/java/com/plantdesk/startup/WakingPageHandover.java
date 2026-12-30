package com.plantdesk.startup;

import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

/** Frees the web port. Lifecycle phases start in ascending order, and Tomcat's is close to the maximum. */
@Component
class WakingPageHandover implements SmartLifecycle {

    private volatile boolean running;

    @Override
    public void start() {
        WakingPage.stop();
        running = true;
    }

    @Override
    public void stop() {
        running = false;
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public int getPhase() {
        return 0;
    }
}
