package com.example.cupid.ui.splash;

/**
 * Khi nào màn chờ được chuyển đi: hết thời gian chờ VÀ màn đang hiện (RESUMED).
 * Mở app lúc màn hình khóa thì activity dừng ngay và đã lưu trạng thái, Navigation bỏ qua navigate();
 * nên hết giờ mà chưa hiện thì đợi tới onResume (mở khóa) mới chuyển, và chỉ chuyển một lần.
 */
final class SplashGate {

    private boolean timeUp;
    private boolean resumed;
    private boolean done;

    /** Hết thời gian chờ. Trả true nếu phải chuyển màn ngay. */
    boolean onTimeUp() {
        timeUp = true;
        return tryOpen();
    }

    /** Màn chờ hiện lại (onResume). Trả true nếu phải chuyển màn ngay. */
    boolean onResumed() {
        resumed = true;
        return tryOpen();
    }

    void onPaused() {
        resumed = false;
    }

    private boolean tryOpen() {
        if (done || !timeUp || !resumed) {
            return false;
        }
        done = true;
        return true;
    }
}
