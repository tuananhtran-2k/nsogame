
package com.nsoz.api.controller;

import com.nsoz.api.ApiServer.ApiResponse;
import com.nsoz.api.model.CurrencyRequest;
import com.nsoz.api.model.ItemRequest;
import com.nsoz.item.Item;
import com.nsoz.item.ItemFactory;
import com.nsoz.model.Char;
import com.nsoz.model.User;
import com.nsoz.model.dto.CreateAccountDto;
import com.nsoz.server.GlobalService;
import com.nsoz.server.ServerManager;
import com.nsoz.util.Log;
import com.nsoz.util.NinjaUtils;
import io.javalin.http.Context;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminController {

    public void addItem(Context ctx) {
        try {
            ItemRequest request = ctx.bodyAsClass(ItemRequest.class);
            
            // Tìm người chơi
            Char player = ServerManager.findCharByName(request.getPlayerName());
            if (player == null) {
                ctx.status(400).json(new ApiResponse(false, "Người chơi không online"));
                return;
            }

            // Kiểm tra hành trang
            if (player.getSlotNull() == 0) {
                ctx.status(400).json(new ApiResponse(false, "Hành trang của người chơi đã đầy"));
                return;
            }

            // Tạo item mới
            Item item = ItemFactory.getInstance().newItem(request.getItemId());
            
            if (item == null) {
                ctx.status(400).json(new ApiResponse(false, "Item không tồn tại"));
                return;
            }
            
            // Thiết lập số lượng
            if (request.getQuantity() > 0) {
                item.setQuantity(request.getQuantity());
            }
            
            // Thiết lập khóa
            item.isLock = request.isLock();
            
            // Thiết lập thời hạn
            if (request.isExpire()) {
                if (request.getExpireTime() > 0) {
                    item.expire = System.currentTimeMillis() + (request.getExpireTime() * 60 * 60 * 1000); // Chuyển giờ sang mili giây
                } else {
                    item.expire = -1; // Item vĩnh viễn
                }
            }

            for (int i = 0; i < request.getQuantity(); i++) {
                Item  newItem = ItemFactory.getInstance().newItem(item.id);
                newItem.setQuantity(1);
                player.addItemToBag(newItem);
            }
            
            // Thêm item vào hành trang
            player.addItemToBag(item);
            // Thông báo toàn server nếu cần
            if (request.isAnnounce()) {
                GlobalService.getInstance().chat("Server", "Chúc mừng " + player.name + " nhận được " + item.template.name);
            }
            
            // Thông báo cho người chơi
            player.serverMessage("Bạn nhận được " + item.template.name);
            
            // Log hành động
            Log.info("Added item "+item.template.name+" to player "+ player.name);
            
            // Trả về kết quả thành công
            ctx.json(new ApiResponse(true, "Đã thêm " + item.template.name + " cho người chơi " + player.name));
            
        } catch (Exception e) {
            Log.error("Error adding item", e);
            ctx.status(500).json(new ApiResponse(false, "Lỗi: " + e.getMessage()));
        }
    }

    public void addCurrency(Context ctx) {
        try {
            CurrencyRequest request = ctx.bodyAsClass(CurrencyRequest.class);
            
            // Tìm người chơi
            Char player = ServerManager.findCharByName(request.getPlayerName());
            if (player == null) {
                ctx.status(400).json(new ApiResponse(false, "Người chơi không online"));
                return;
            }

            StringBuilder message = new StringBuilder("Bạn nhận được ");
            boolean added = false;

            // Thêm yên
            if (request.getYen() > 0) {
                player.addYen(request.getYen());
                message.append(NinjaUtils.getCurrency(request.getYen())).append(" yên, ");
                added = true;
            }
            
            // Thêm xu
            if (request.getXu() > 0) {
                player.addCoin(request.getXu());
                message.append(NinjaUtils.getCurrency(request.getXu())).append(" xu, ");
                added = true;
            }
            
            // Thêm lượng
            if (request.getLuong() > 0) {
                player.addGold(request.getLuong());
                message.append(NinjaUtils.getCurrency(request.getLuong())).append(" lượng, ");
                added = true;
            }
            
            if (added) {
                // Xóa dấu phẩy và khoảng trắng ở cuối
                message.setLength(message.length() - 2);
                
                // Thông báo cho người chơi
                player.serverMessage(message.toString());
                
                // Thông báo toàn server nếu cần
                if (request.isAnnounce()) {
                    GlobalService.getInstance().chat("Server", "Chúc mừng " + player.name + " nhận được " + message);
                }
                
                // Log hành động
                Log.info("Added currency to player "+player.name+": "+ message);
                
                // Trả về kết quả thành công
                ctx.json(new ApiResponse(true, "Đã thêm tiền tệ cho người chơi " + player.name));
            } else {
                ctx.status(400).json(new ApiResponse(false, "Không có tiền tệ nào được thêm"));
            }
        } catch (Exception e) {
            Log.error("Error adding currency", e);
            ctx.status(500).json(new ApiResponse(false, "Lỗi: " + e.getMessage()));
        }
    }

    public void getOnlinePlayers(Context ctx) {
        try {
            List<Map<String, Object>> players = new ArrayList<>();
            
            for (Char player : ServerManager.getChars()) {
                Map<String, Object> playerInfo = new HashMap<>();
                playerInfo.put("name", player.name);
                playerInfo.put("level", player.level);
                playerInfo.put("gender", player.gender);
                playerInfo.put("classId", player.classId);
                playerInfo.put("clan", player.clan != null ? player.clan.name : "");
                
                players.add(playerInfo);
            }
            
            ctx.json(new ApiResponse(true, "Danh sách người chơi online", players));
        } catch (Exception e) {
            Log.error("Error getting online players", e);
            ctx.status(500).json(new ApiResponse(false, "Lỗi: " + e.getMessage()));
        }
    }

    public void createAccount(Context ctx){
        try{
            CreateAccountDto body = ctx.bodyAsClass(CreateAccountDto.class);
            CreateAccountDto response = User.createAccount(body);

            if(response!= null){
                ctx.json(new ApiResponse(true, "Tạo tài khoản thành công", response));
            }else{
                ctx.status(500).json(new ApiResponse(false, "Error create account"));
            }

        }catch (Exception e){
            Log.error("Error creating account", e);
            ctx.status(500).json(new ApiResponse(false, "Error create account: " + e.getMessage()));
        }
    }
}
