package flyfire.logic.input;

/**
 * Lưu trữ trạng thái thao tác (ý định) của người chơi trong mỗi frame.
 * Lớp trung gian giúp tách biệt việc đọc phím/chuột khỏi xử lý vật lý và camera.
 */
public class PlayerInputState {
    public float moveForward;
    public float moveRight;
    public float moveUp;

    public boolean sprint;
    public boolean sprintLocked;
    public boolean crouch;
    public boolean jumpJustPressed;
    public boolean flyToggleJustPressed;

    public float lookDeltaX;
    public float lookDeltaY;
    public float scrollDeltaY;
    public boolean targetLocked;

    /**
     * Đặt lại các giá trị tích lũy theo từng frame (chuột, nút bấm một lần)
     * sau khi hệ thống camera và vật lý đã xử lý xong.
     */
    public void resetFrameDeltas() {
        lookDeltaX = 0f;
        lookDeltaY = 0f;
        scrollDeltaY = 0f;
        jumpJustPressed = false;
        flyToggleJustPressed = false;
    }
}
