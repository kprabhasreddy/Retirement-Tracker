package com.retirement.gwt.client;

import com.google.gwt.core.client.GWT;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.event.dom.client.KeyUpEvent;
import com.google.gwt.event.dom.client.KeyUpHandler;
import com.google.gwt.http.client.*;
import com.google.gwt.json.client.JSONObject;
import com.google.gwt.json.client.JSONParser;
import com.google.gwt.user.client.ui.*;

/**
 * GWT Widget for simulating employer match calculations.
 * Provides real-time "what-if" scenarios for contribution planning.
 */
public class ContributionCalculatorWidget extends Composite {

    private final TextBox amountInput;
    private final Label matchResultLabel;
    private final Label totalResultLabel;
    private final Label remainingLabel;
    private final Label warningLabel;
    private final Button calculateButton;
    private final FlowPanel resultPanel;

    public ContributionCalculatorWidget() {
        // Main container
        FlowPanel mainPanel = new FlowPanel();
        mainPanel.setStyleName("gwt-calculator-widget");

        // Title
        Label title = new Label("Match Calculator");
        title.setStyleName("widget-title");
        mainPanel.add(title);

        // Description
        Label description = new Label("Enter a proposed contribution amount to see your estimated employer match.");
        description.setStyleName("widget-description");
        mainPanel.add(description);

        // Input section
        FlowPanel inputPanel = new FlowPanel();
        inputPanel.setStyleName("input-section");

        Label amountLabel = new Label("Contribution Amount ($):");
        amountLabel.setStyleName("input-label");
        inputPanel.add(amountLabel);

        amountInput = new TextBox();
        amountInput.setStyleName("amount-input");
        amountInput.getElement().setAttribute("type", "number");
        amountInput.getElement().setAttribute("min", "0");
        amountInput.getElement().setAttribute("step", "100");
        amountInput.getElement().setAttribute("placeholder", "Enter amount");
        inputPanel.add(amountInput);

        calculateButton = new Button("Calculate Match");
        calculateButton.setStyleName("btn btn-primary calculate-btn");
        inputPanel.add(calculateButton);

        mainPanel.add(inputPanel);

        // Results section
        resultPanel = new FlowPanel();
        resultPanel.setStyleName("result-section");
        resultPanel.setVisible(false);

        matchResultLabel = new Label();
        matchResultLabel.setStyleName("result-value match-value");
        resultPanel.add(createResultRow("Employer Match:", matchResultLabel));

        totalResultLabel = new Label();
        totalResultLabel.setStyleName("result-value total-value");
        resultPanel.add(createResultRow("Total Contribution:", totalResultLabel));

        remainingLabel = new Label();
        remainingLabel.setStyleName("result-value remaining-value");
        resultPanel.add(createResultRow("Remaining Allowance:", remainingLabel));

        warningLabel = new Label();
        warningLabel.setStyleName("warning-label");
        warningLabel.setVisible(false);
        resultPanel.add(warningLabel);

        mainPanel.add(resultPanel);

        // Event handlers
        calculateButton.addClickHandler(new ClickHandler() {
            @Override
            public void onClick(ClickEvent event) {
                calculateMatch();
            }
        });

        amountInput.addKeyUpHandler(new KeyUpHandler() {
            @Override
            public void onKeyUp(KeyUpEvent event) {
                // Auto-calculate on Enter key
                if (event.getNativeKeyCode() == 13) {
                    calculateMatch();
                }
            }
        });

        // Initialize composite
        initWidget(mainPanel);
    }

    private FlowPanel createResultRow(String label, Label valueLabel) {
        FlowPanel row = new FlowPanel();
        row.setStyleName("result-row");

        Label labelWidget = new Label(label);
        labelWidget.setStyleName("result-label");
        row.add(labelWidget);
        row.add(valueLabel);

        return row;
    }

    private void calculateMatch() {
        String amountStr = amountInput.getValue().trim();
        if (amountStr.isEmpty()) {
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            warningLabel.setText("Please enter a valid number");
            warningLabel.setVisible(true);
            return;
        }

        if (amount <= 0) {
            warningLabel.setText("Amount must be greater than zero");
            warningLabel.setVisible(true);
            return;
        }

        // Disable button during request
        calculateButton.setEnabled(false);
        calculateButton.setText("Calculating...");

        // Build request
        String url = "/api/contributions/simulate-match";
        String jsonBody = "{\"proposedAmount\": " + amount + "}";

        RequestBuilder builder = new RequestBuilder(RequestBuilder.POST, url);
        builder.setHeader("Content-Type", "application/json");

        try {
            builder.sendRequest(jsonBody, new RequestCallback() {
                @Override
                public void onResponseReceived(Request request, Response response) {
                    calculateButton.setEnabled(true);
                    calculateButton.setText("Calculate Match");

                    if (response.getStatusCode() == 200) {
                        handleSuccessResponse(response.getText());
                    } else if (response.getStatusCode() == 401) {
                        warningLabel.setText("Please log in to use the calculator");
                        warningLabel.setVisible(true);
                        resultPanel.setVisible(false);
                    } else {
                        warningLabel.setText("Error: " + response.getStatusText());
                        warningLabel.setVisible(true);
                    }
                }

                @Override
                public void onError(Request request, Throwable exception) {
                    calculateButton.setEnabled(true);
                    calculateButton.setText("Calculate Match");
                    warningLabel.setText("Network error. Please try again.");
                    warningLabel.setVisible(true);
                    GWT.log("Request error", exception);
                }
            });
        } catch (RequestException e) {
            calculateButton.setEnabled(true);
            calculateButton.setText("Calculate Match");
            warningLabel.setText("Failed to send request");
            warningLabel.setVisible(true);
            GWT.log("RequestException", e);
        }
    }

    private void handleSuccessResponse(String jsonResponse) {
        try {
            JSONObject json = JSONParser.parseStrict(jsonResponse).isObject();

            double proposedAmount = json.get("proposedAmount").isNumber().doubleValue();
            double estimatedMatch = json.get("estimatedMatch").isNumber().doubleValue();
            double totalContribution = json.get("totalContribution").isNumber().doubleValue();
            double remainingAllowance = json.get("remainingAllowance").isNumber().doubleValue();
            boolean wouldExceedLimit = json.get("wouldExceedLimit").isBoolean().booleanValue();

            // Update labels
            matchResultLabel.setText(formatCurrency(estimatedMatch));
            totalResultLabel.setText(formatCurrency(totalContribution));
            remainingLabel.setText(formatCurrency(remainingAllowance));

            // Show warning if exceeds limit
            if (wouldExceedLimit) {
                warningLabel.setText("Warning: This contribution would exceed your annual limit!");
                warningLabel.setStyleName("warning-label exceeded");
                warningLabel.setVisible(true);
            } else {
                warningLabel.setVisible(false);
            }

            resultPanel.setVisible(true);

        } catch (Exception e) {
            warningLabel.setText("Error parsing response");
            warningLabel.setVisible(true);
            GWT.log("JSON parse error", e);
        }
    }

    private String formatCurrency(double amount) {
        return "$" + numberFormat(amount);
    }

    private native String numberFormat(double value) /*-{
        return value.toLocaleString('en-US', {minimumFractionDigits: 2, maximumFractionDigits: 2});
    }-*/;
}
