package com.retirement.gwt.client;

import com.google.gwt.core.client.EntryPoint;
import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.ui.RootPanel;

/**
 * GWT Entry Point for the Retirement Tracker application.
 * Initializes and attaches GWT widgets to the page.
 */
public class RetirementEntryPoint implements EntryPoint {

    @Override
    public void onModuleLoad() {
        GWT.log("Retirement GWT module loaded");

        // Attach the contribution calculator widget if container exists
        RootPanel calculatorContainer = RootPanel.get("gwt-calculator");
        if (calculatorContainer != null) {
            calculatorContainer.clear();
            calculatorContainer.add(new ContributionCalculatorWidget());
            GWT.log("ContributionCalculatorWidget attached");
        }

        // Attach the balance chart widget if container exists
        RootPanel chartContainer = RootPanel.get("gwt-balance-chart");
        if (chartContainer != null) {
            chartContainer.clear();
            chartContainer.add(new BalanceChartWidget());
            GWT.log("BalanceChartWidget attached");
        }
    }
}
