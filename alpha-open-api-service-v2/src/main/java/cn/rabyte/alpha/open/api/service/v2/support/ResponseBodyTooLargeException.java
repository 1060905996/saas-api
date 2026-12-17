package cn.rabyte.alpha.open.api.service.v2.support;

/**
 * 流式读取 Open API JSON 响应体时超过配置上限。
 */
public class ResponseBodyTooLargeException extends IllegalStateException {

    private final int maxBodyBytes;

    private final long actualBytes;

    public ResponseBodyTooLargeException(int maxBodyBytes, long actualBytes) {
        super("Open API 响应体超过上限: maxBytes=" + maxBodyBytes + ", actualBytes=" + actualBytes);
        this.maxBodyBytes = maxBodyBytes;
        this.actualBytes = actualBytes;
    }

    public int getMaxBodyBytes() {
        return maxBodyBytes;
    }

    public long getActualBytes() {
        return actualBytes;
    }
}
