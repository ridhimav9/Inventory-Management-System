import javafx.application.Application; 
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import javafx.geometry.Insets;
import javafx.geometry.Pos;

import java.time.LocalDate;
import java.util.*;

abstract class AbstractProd<T> {
    String id;
    String name;
    double price;
    String type; // "good" or "cargo"
    int qty;

    public AbstractProd(String id, String name, int qty, double price, String type) {
        this.id = id;
        this.name = name;
        this.qty = qty;
        this.price = price;
        this.type = type;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public int getQty() { return qty; }
    public double getPrice() { return price; }
    public String getType() { return type; }

    public synchronized void setQty(int qty) { this.qty = qty; }
}

class Prod extends AbstractProd<Prod> {
    public Prod(String id, String name, int qty, double price, String type) {
        super(id, name, qty, price, type);
    }
}

interface ProductManager<T extends AbstractProd<T>> {
    void addProd(T p);
    void addExistingProd(String id, int qty);
}

class Inv {
    Map<String, Prod> prods = new HashMap<>();
    int totalProducts = 0;

    synchronized void addProd(Prod p) {
        prods.put(p.getId(), p);
        totalProducts += p.getQty();
    }

    synchronized String procureProd(String id, int qty, String mode) {
        Prod p = prods.get(id);

        if (id == null || id.isEmpty()) {
            return "Product not found: ID is missing.";
        }

        if (p == null || (p.getName() == null || p.getName().isEmpty())) {
            return "Product not found: " + id;
        }

        if (p.getQty() >= qty) {
            p.setQty(p.getQty() - qty);
            totalProducts -= qty;
            LocalDate deliveryDate = LocalDate.now().plusDays(7);
            return "Procured " + qty + " of " + p.getName() + "\nExpected Delivery Date: " + deliveryDate;
        } else {
            return "Product out of stock: " + p.getName();
        }
    }

    synchronized Prod[] getProds() {
        return prods.values().toArray(new Prod[0]);
    }

    synchronized int getTotalProducts() {
        return totalProducts;
    }
}

class Mgr implements ProductManager<Prod> {
    Inv inv;

    public Mgr(Inv inv) {
        this.inv = inv;
    }

    public void addProd(Prod p) {
        inv.addProd(p);
    }

    public void addExistingProd(String id, int qty) {
        synchronized (inv) {
            Prod existingProd = inv.prods.get(id);
            if (existingProd != null) {
                existingProd.setQty(existingProd.getQty() + qty);
            }
        }
    }
}

public class INVENTORY extends Application {
    Inv inv = new Inv();
    Mgr mgr = new Mgr(inv);
    int idCounter = 5;

    public void start(Stage stage) {
        GridPane layout = new GridPane();
        layout.setAlignment(Pos.CENTER);
        layout.setVgap(10);
        layout.setHgap(10);
        layout.setPadding(new Insets(20));
        TextArea prodList = new TextArea();
        TextField nameInput = new TextField();
        TextField qtyInput = new TextField();
        TextField priceInput = new TextField();
        TextField modeInput = new TextField();
        TextField existingProdIdInput = new TextField();

        Button procureBtn = new Button("Procure Product");
        Button addProdBtn = new Button("Add New Product");
        Button addExistingProdBtn = new Button("Update Existing Product");

        TextArea orderConf = new TextArea();
        TextArea itemAddedNotif = new TextArea();

        // Initial products
        mgr.addProd(new Prod("1", "Laptop", 20, 1500.00, "good"));
        mgr.addProd(new Prod("2", "Container", 5, 5000.00, "cargo"));
        mgr.addProd(new Prod("3", "Tablet", 15, 300.00, "good"));
        mgr.addProd(new Prod("4", "Smartphone", 25, 800.00, "good"));

        prodList.setEditable(false);
        orderConf.setEditable(false);
        itemAddedNotif.setEditable(false);

        updateProdList(prodList);

        // Event handlers
        procureBtn.setOnAction(event -> handleProcurement(existingProdIdInput, qtyInput, modeInput, orderConf, prodList));

        addProdBtn.setOnAction(event -> {
            String name = nameInput.getText();
            int qty;
            double price;
            String mode = modeInput.getText().trim();

            try {
                qty = Integer.parseInt(qtyInput.getText());
                price = Double.parseDouble(priceInput.getText());

                if (mode.isEmpty()) {
                    itemAddedNotif.appendText("Enter product type\n");
                } else {
                    Prod p = new Prod(String.valueOf(idCounter++), name, qty, price, mode);
                    mgr.addProd(p);
                    itemAddedNotif.appendText("Added " + name + " to inventory with shipment mode: " + mode + ".\n");
                    updateProdList(prodList);
                }
            } catch (NumberFormatException ex) {
                itemAddedNotif.appendText("Invalid quantity or price.\n");
            }
        });

        addExistingProdBtn.setOnAction(event -> {
            String id = existingProdIdInput.getText().trim();
            int qty;

            try {
                qty = Integer.parseInt(qtyInput.getText());
                Prod existingProd = inv.prods.get(id);

                if (existingProd == null) {
                    itemAddedNotif.appendText("Error: Product ID " + id + " not found. Please enter a valid ID.\n");
                } else {
                    // Add to the existing quantity instead of replacing it
                    existingProd.setQty(existingProd.getQty() + qty);
                    itemAddedNotif.appendText("Updated Product ID: " + id + ", New Quantity: " + existingProd.getQty() + ".\n");
                    updateProdList(prodList);
                }
            } catch (NumberFormatException ex) {
                itemAddedNotif.appendText("Invalid quantity. Please enter a numeric value.\n");
            }
        });

        layout.add(new Label("Product Name:"), 0, 0);
        layout.add(nameInput, 1, 0);
        layout.add(new Label("Quantity:"), 0, 1);
        layout.add(qtyInput, 1, 1);
        layout.add(new Label("Price:"), 0, 2);
        layout.add(priceInput, 1, 2);

        layout.add(addProdBtn, 0, 3);
        layout.add(addExistingProdBtn, 1, 3);

        layout.add(new Label("Existing Product ID:"), 0, 4);
        layout.add(existingProdIdInput, 1, 4);

        layout.add(new Label("Shipment Mode (land/sea):"), 0, 5);
        layout.add(modeInput, 1, 5);

        layout.add(procureBtn, 0, 6);

        layout.add(new Label("Product List:"), 0, 7);
        layout.add(prodList, 0, 8, 2, 1);

        layout.add(new Label("Order Confirmation:"), 0, 9);
        layout.add(orderConf, 0, 10, 2, 1);

        layout.add(new Label("Item Added Notifications:"), 0, 11);
        layout.add(itemAddedNotif, 0, 12, 2, 1);

        Scene scene = new Scene(layout, 600, 600);
        stage.setTitle("Inventory Management System");
        stage.setScene(scene);
        stage.show();
    }

    void handleProcurement(TextField existingProdIdInput, TextField qtyInput, TextField modeInput, TextArea orderConf, TextArea prodList) {
        String id = existingProdIdInput.getText();
        int qty;
        String mode = modeInput.getText().toLowerCase();

        if (!mode.equals("land") && !mode.equals("sea")) {
            orderConf.appendText("Please enter a valid mode of shipment (land/sea).\n");
            return;
        }

        try {
            qty = Integer.parseInt(qtyInput.getText());

            // Create a new thread for procurement
            new Thread(() -> {
                String result = inv.procureProd(id, qty, mode);
                // Update the UI components on the JavaFX Application Thread
                javafx.application.Platform.runLater(() -> {
                    orderConf.appendText(result + "\n");
                    updateProdList(prodList);
                });
            }).start();
        } catch (NumberFormatException ex) {
            orderConf.appendText("Please enter a valid quantity.\n");
        }
    }

    void updateProdList(TextArea prodList) {
        StringBuilder sb = new StringBuilder();
        for (Prod p : inv.getProds()) {
            sb.append("ID: ").append(p.getId())
              .append(", Name: ").append(p.getName())
              .append(", Quantity: ").append(p.getQty())
              .append(", Price: ").append(p.getPrice())
              .append(", Type: ").append(p.getType()).append("\n");
        }
        prodList.setText(sb.toString());
    }

    public static void main(String[] args) {
        launch(args);
    }
