package com.retirement.gwt.client.events;

import com.google.gwt.event.shared.GwtEvent;

/**
 * GWT Event for contribution-related updates.
 * Demonstrates GWT EventBus pattern for widget communication.
 */
public class ContributionEvent extends GwtEvent<ContributionEventHandler> {

    public static final Type<ContributionEventHandler> TYPE = new Type<>();

    public enum EventType {
        CONTRIBUTION_ADDED,
        CONTRIBUTION_SIMULATED,
        BALANCE_UPDATED
    }

    private final EventType eventType;
    private final double amount;
    private final double matchAmount;

    public ContributionEvent(EventType eventType, double amount, double matchAmount) {
        this.eventType = eventType;
        this.amount = amount;
        this.matchAmount = matchAmount;
    }

    public ContributionEvent(EventType eventType) {
        this(eventType, 0, 0);
    }

    @Override
    public Type<ContributionEventHandler> getAssociatedType() {
        return TYPE;
    }

    @Override
    protected void dispatch(ContributionEventHandler handler) {
        handler.onContributionEvent(this);
    }

    public EventType getEventType() {
        return eventType;
    }

    public double getAmount() {
        return amount;
    }

    public double getMatchAmount() {
        return matchAmount;
    }

    public double getTotalAmount() {
        return amount + matchAmount;
    }
}
