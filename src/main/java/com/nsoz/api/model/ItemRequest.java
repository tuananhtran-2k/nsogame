
package com.nsoz.api.model;

import lombok.Data;

@Data
public class ItemRequest {
    private String playerName;
    private int itemId;
    private int quantity = 1;
    private boolean isLock = true;
    private boolean expire = false;
    private int expireTime = 0; // in hours, 0 means permanent
    private boolean announce = false;
}
