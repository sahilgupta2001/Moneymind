package com.moneymind.paymentimport.entity;

/** How the message reached us: pasted in the UI, or auto-forwarded to the webhook. */
public enum ImportSource {
    PASTE,
    WEBHOOK
}
