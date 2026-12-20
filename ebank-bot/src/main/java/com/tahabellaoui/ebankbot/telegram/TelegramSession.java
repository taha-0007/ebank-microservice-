package com.tahabellaoui.ebankbot.telegram;

import java.math.BigDecimal;

public class TelegramSession {

    private TelegramConversationState state = TelegramConversationState.IDLE;
    private BigDecimal amount;
    private Integer durationMonths;

    public TelegramConversationState getState() {
        return state;
    }

    public void setState(TelegramConversationState state) {
        this.state = state;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Integer getDurationMonths() {
        return durationMonths;
    }

    public void setDurationMonths(Integer durationMonths) {
        this.durationMonths = durationMonths;
    }

    public void reset() {
        state = TelegramConversationState.IDLE;
        amount = null;
        durationMonths = null;
    }
}
