
package com.nsoz.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.nsoz.api.controller.AdminController;
import com.nsoz.util.Log;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.json.JavalinJackson;

public class ApiServer {
    private static ApiServer instance;
    private Javalin app;
    private final int port;
    private final String apiKey;

    public static ApiServer getInstance() {
        if (instance == null) {
            instance = new ApiServer(8888, "hehehe"); // Thay đổi port và API key theo nhu cầu
        }
        return instance;
    }

    private ApiServer(int port, String apiKey) {
        this.port = port;
        this.apiKey = apiKey;
    }

    public void start() {
        if (app != null) {
            Log.info("API server is already running");
            return;
        }
        ObjectMapper om = new ObjectMapper()
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        app = Javalin.create(config -> {
            config.http.defaultContentType = "application/json";
            config.jsonMapper(new JavalinJackson(om, false));
        }).start(port);

        // Middleware để kiểm tra API key
        app.before("/api/*", this::validateApiKey);

        // Đăng ký các routes
        registerRoutes();

        Log.info("API server started on port "+ port);
    }

    private void validateApiKey(Context ctx) {
        String providedKey = ctx.header("X-API-Key");
        if (providedKey == null || !providedKey.equals(apiKey)) {
            ctx.status(401).json(new ApiResponse(false, "Unauthorized: Invalid API key"));
            ctx.skipRemainingHandlers();
        }
    }

    private void registerRoutes() {
        AdminController adminController = new AdminController();

        // Admin routes
        app.post("/api/admin/add-item", adminController::addItem);
        app.post("/api/admin/add-currency", adminController::addCurrency);
        app.get("/api/admin/online-players", adminController::getOnlinePlayers);
        app.post("/api/admin/create-account", adminController::createAccount);
        
        // Thêm route xử lý lỗi
        app.exception(Exception.class, (e, ctx) -> {
            Log.error("Error in API request", e);
            ctx.status(500).json(new ApiResponse(false, "Internal server error: " + e.getMessage()));
        });
        
        // Route mặc định cho các endpoint không tồn tại
        app.error(404, ctx -> {
            ctx.json(new ApiResponse(false, "Not found: The requested endpoint does not exist"));
        });
    }

    public void stop() {
        if (app != null) {
            app.stop();
            app = null;
            Log.info("API server stopped");
        }
    }

    // Class phản hồi API
    public static class ApiResponse {
        private boolean success;
        private String message;
        private Object data;

        public ApiResponse(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public ApiResponse(boolean success, String message, Object data) {
            this.success = success;
            this.message = message;
            this.data = data;
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }

        public Object getData() {
            return data;
        }
    }
}
