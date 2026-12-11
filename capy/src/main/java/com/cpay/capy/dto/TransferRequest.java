
package com.cpay.capy.dto;

import java.math.BigDecimal;

public class TransferRequest {

    private Long senderId;
    private Long receiverId;
    private BigDecimal amount;
    private String description;

    public TransferRequest() {
    }

    public Long getSenderId() {
        return senderId;
    }

    public void setSenderId(Long senderId) {
        this.senderId = senderId;
    }

    public Long getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(Long receiverId) {
        this.receiverId = receiverId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isValid() {
        return senderId != null
                && senderId > 0
                && receiverId != null
                && receiverId > 0
                && !senderId.equals(receiverId)
                && amount != null
                && amount.compareTo(BigDecimal.ZERO) > 0
                && amount.scale() <= 2;
    }
}
