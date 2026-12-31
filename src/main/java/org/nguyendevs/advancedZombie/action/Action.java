package org.nguyendevs.advancedZombie.action;

public interface Action {

    Result start();

    Result tick();

    void cancel();

    enum Result {
        RUNNING,
        DONE,
        FAILED
    }
}
