
package com.nsoz.api.model;

import lombok.Data;

@Data
public class CurrencyRequest {
    private String playerName;
    private long yen = 0;
    private long xu = 0;
    private int luong = 0;
    private boolean announce = false;
}
