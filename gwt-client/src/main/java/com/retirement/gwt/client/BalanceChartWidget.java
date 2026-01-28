package com.retirement.gwt.client;

import com.google.gwt.core.client.GWT;
import com.google.gwt.http.client.*;
import com.google.gwt.json.client.JSONObject;
import com.google.gwt.json.client.JSONParser;
import com.google.gwt.user.client.ui.*;

/**
 * GWT Widget for displaying account balance in a visual format.
 * Shows vested vs unvested balance breakdown.
 */
public class BalanceChartWidget extends Composite {

    private final FlowPanel chartPanel;
    private final Label totalLabel;
    private final Label vestedLabel;
    private final Label unvestedLabel;
    private final Label vestingLabel;
    private final HTML progressBar;

    public BalanceChartWidget() {
        FlowPanel mainPanel = new FlowPanel();
        mainPanel.setStyleName("gwt-balance-widget");

        // Title
        Label title = new Label("Balance Overview");
        title.setStyleName("widget-title");
        mainPanel.add(title);

        // Chart container
        chartPanel = new FlowPanel();
        chartPanel.setStyleName("balance-chart");

        // Progress bar for vesting visualization
        progressBar = new HTML();
        progressBar.setStyleName("vesting-progress");
        chartPanel.add(progressBar);

        // Balance labels
        FlowPanel labelsPanel = new FlowPanel();
        labelsPanel.setStyleName("balance-labels");

        totalLabel = new Label("Total: Loading...");
        totalLabel.setStyleName("total-balance");
        labelsPanel.add(totalLabel);

        vestedLabel = new Label("Vested: Loading...");
        vestedLabel.setStyleName("vested-balance");
        labelsPanel.add(vestedLabel);

        unvestedLabel = new Label("Unvested: Loading...");
        unvestedLabel.setStyleName("unvested-balance");
        labelsPanel.add(unvestedLabel);

        vestingLabel = new Label("Vesting: Loading...");
        vestingLabel.setStyleName("vesting-percentage");
        labelsPanel.add(vestingLabel);

        chartPanel.add(labelsPanel);
        mainPanel.add(chartPanel);

        // Refresh button
        Button refreshButton = new Button("Refresh");
        refreshButton.setStyleName("btn btn-secondary btn-sm");
        refreshButton.addClickHandler(event -> loadAccountData());
        mainPanel.add(refreshButton);

        initWidget(mainPanel);

        // Load data on initialization
        loadAccountData();
    }

    private void loadAccountData() {
        String url = "/api/account/summary";

        RequestBuilder builder = new RequestBuilder(RequestBuilder.GET, url);

        try {
            builder.sendRequest(null, new RequestCallback() {
                @Override
                public void onResponseReceived(Request request, Response response) {
                    if (response.getStatusCode() == 200) {
                        handleSuccessResponse(response.getText());
                    } else if (response.getStatusCode() == 401) {
                        showLoginRequired();
                    } else {
                        showError("Failed to load data");
                    }
                }

                @Override
                public void onError(Request request, Throwable exception) {
                    showError("Network error");
                    GWT.log("Request error", exception);
                }
            });
        } catch (RequestException e) {
            showError("Request failed");
            GWT.log("RequestException", e);
        }
    }

    private void handleSuccessResponse(String jsonResponse) {
        try {
            JSONObject json = JSONParser.parseStrict(jsonResponse).isObject();

            double totalBalance = json.get("totalBalance").isNumber().doubleValue();
            double vestedBalance = json.get("vestedBalance").isNumber().doubleValue();
            double unvestedBalance = json.get("unvestedBalance").isNumber().doubleValue();
            int vestingPercentage = (int) json.get("vestingPercentage").isNumber().doubleValue();

            // Update labels
            totalLabel.setText("Total: " + formatCurrency(totalBalance));
            vestedLabel.setText("Vested: " + formatCurrency(vestedBalance));
            unvestedLabel.setText("Unvested: " + formatCurrency(unvestedBalance));
            vestingLabel.setText("Vesting: " + vestingPercentage + "%");

            // Update progress bar
            updateProgressBar(vestingPercentage);

        } catch (Exception e) {
            showError("Error parsing data");
            GWT.log("JSON parse error", e);
        }
    }

    private void updateProgressBar(int percentage) {
        String color = percentage >= 100 ? "#48bb78" :
                       percentage >= 60 ? "#ecc94b" : "#f56565";

        String html = "<div class='progress-container'>" +
                "<div class='progress-bar' style='width: " + percentage + "%; background-color: " + color + ";'></div>" +
                "<span class='progress-text'>" + percentage + "% Vested</span>" +
                "</div>";

        progressBar.setHTML(html);
    }

    private void showLoginRequired() {
        totalLabel.setText("Please log in to view");
        vestedLabel.setText("");
        unvestedLabel.setText("");
        vestingLabel.setText("");
        progressBar.setHTML("");
    }

    private void showError(String message) {
        totalLabel.setText(message);
        vestedLabel.setText("");
        unvestedLabel.setText("");
        vestingLabel.setText("");
    }

    private String formatCurrency(double amount) {
        return "$" + numberFormat(amount);
    }

    private native String numberFormat(double value) /*-{
        return value.toLocaleString('en-US', {minimumFractionDigits: 2, maximumFractionDigits: 2});
    }-*/;
}
