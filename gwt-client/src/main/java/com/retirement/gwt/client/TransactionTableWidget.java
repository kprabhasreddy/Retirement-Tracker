package com.retirement.gwt.client;

import com.google.gwt.cell.client.TextCell;
import com.google.gwt.core.client.GWT;
import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.JsArray;
import com.google.gwt.http.client.*;
import com.google.gwt.json.client.JSONArray;
import com.google.gwt.json.client.JSONObject;
import com.google.gwt.json.client.JSONParser;
import com.google.gwt.user.cellview.client.CellTable;
import com.google.gwt.user.cellview.client.Column;
import com.google.gwt.user.cellview.client.SimplePager;
import com.google.gwt.user.cellview.client.TextColumn;
import com.google.gwt.user.client.ui.*;
import com.google.gwt.view.client.ListDataProvider;

import java.util.ArrayList;
import java.util.List;

/**
 * GWT Widget using CellTable for displaying contribution history.
 * Demonstrates GWT's data binding and pagination capabilities.
 */
public class TransactionTableWidget extends Composite {

    private final CellTable<ContributionData> table;
    private final ListDataProvider<ContributionData> dataProvider;
    private final Label statusLabel;

    /**
     * Simple data class for contributions.
     */
    public static class ContributionData {
        public String date;
        public String type;
        public String amount;
        public String match;
        public String total;

        public ContributionData(String date, String type, String amount, String match, String total) {
            this.date = date;
            this.type = type;
            this.amount = amount;
            this.match = match;
            this.total = total;
        }
    }

    public TransactionTableWidget() {
        FlowPanel mainPanel = new FlowPanel();
        mainPanel.setStyleName("gwt-transaction-widget");

        // Title
        Label title = new Label("Transaction History");
        title.setStyleName("widget-title");
        mainPanel.add(title);

        // Status label
        statusLabel = new Label("Loading...");
        statusLabel.setStyleName("status-label");
        mainPanel.add(statusLabel);

        // Create CellTable
        table = new CellTable<>(10);
        table.setStyleName("gwt-cell-table");

        // Define columns
        TextColumn<ContributionData> dateColumn = new TextColumn<ContributionData>() {
            @Override
            public String getValue(ContributionData object) {
                return object.date;
            }
        };
        table.addColumn(dateColumn, "Date");

        TextColumn<ContributionData> typeColumn = new TextColumn<ContributionData>() {
            @Override
            public String getValue(ContributionData object) {
                return object.type;
            }
        };
        table.addColumn(typeColumn, "Type");

        TextColumn<ContributionData> amountColumn = new TextColumn<ContributionData>() {
            @Override
            public String getValue(ContributionData object) {
                return object.amount;
            }
        };
        table.addColumn(amountColumn, "Contribution");

        TextColumn<ContributionData> matchColumn = new TextColumn<ContributionData>() {
            @Override
            public String getValue(ContributionData object) {
                return object.match;
            }
        };
        table.addColumn(matchColumn, "Match");

        TextColumn<ContributionData> totalColumn = new TextColumn<ContributionData>() {
            @Override
            public String getValue(ContributionData object) {
                return object.total;
            }
        };
        table.addColumn(totalColumn, "Total");

        // Set up data provider
        dataProvider = new ListDataProvider<>();
        dataProvider.addDataDisplay(table);

        mainPanel.add(table);

        // Pager
        SimplePager pager = new SimplePager();
        pager.setDisplay(table);
        mainPanel.add(pager);

        // Refresh button
        Button refreshButton = new Button("Refresh");
        refreshButton.setStyleName("btn btn-secondary btn-sm");
        refreshButton.addClickHandler(event -> loadTransactions());
        mainPanel.add(refreshButton);

        initWidget(mainPanel);

        // Load data
        loadTransactions();
    }

    private void loadTransactions() {
        statusLabel.setText("Loading...");

        String url = "/api/contributions";
        RequestBuilder builder = new RequestBuilder(RequestBuilder.GET, url);

        try {
            builder.sendRequest(null, new RequestCallback() {
                @Override
                public void onResponseReceived(Request request, Response response) {
                    if (response.getStatusCode() == 200) {
                        handleSuccessResponse(response.getText());
                    } else if (response.getStatusCode() == 401) {
                        statusLabel.setText("Please log in to view transactions");
                    } else {
                        statusLabel.setText("Error loading transactions");
                    }
                }

                @Override
                public void onError(Request request, Throwable exception) {
                    statusLabel.setText("Network error");
                    GWT.log("Request error", exception);
                }
            });
        } catch (RequestException e) {
            statusLabel.setText("Request failed");
            GWT.log("RequestException", e);
        }
    }

    private void handleSuccessResponse(String jsonResponse) {
        try {
            JSONArray array = JSONParser.parseStrict(jsonResponse).isArray();
            List<ContributionData> contributions = new ArrayList<>();

            for (int i = 0; i < array.size(); i++) {
                JSONObject obj = array.get(i).isObject();

                String date = obj.get("contributionDate").isString().stringValue();
                String type = obj.get("typeDisplayName").isString().stringValue();
                String amount = formatCurrency(obj.get("amount").isNumber().doubleValue());
                String match = formatCurrency(obj.get("matchAmount").isNumber().doubleValue());
                String total = formatCurrency(obj.get("totalContribution").isNumber().doubleValue());

                contributions.add(new ContributionData(date, type, amount, match, total));
            }

            // Update data provider
            dataProvider.getList().clear();
            dataProvider.getList().addAll(contributions);

            statusLabel.setText("Showing " + contributions.size() + " contributions");

        } catch (Exception e) {
            statusLabel.setText("Error parsing data");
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
