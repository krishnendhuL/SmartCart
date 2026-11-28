
package com.smartcart.view;

import com.smartcart.dao.OrderDAO;
import com.smartcart.model.Order;
import com.smartcart.model.OrderItem;
import com.smartcart.util.SessionManager;
import com.smartcart.util.UITheme;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

public class OrderHistoryDialog extends JDialog {

    private final OrderDAO orderDAO = new OrderDAO();
    private final DefaultTableModel tableModel;

    public OrderHistoryDialog(Window owner) {
        super(owner, "SmartCart - Order History", ModalityType.APPLICATION_MODAL);

        setSize(850, 520);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(12, 12));

        JLabel heading = new JLabel("Your Order History");
        heading.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        heading.setBorder(BorderFactory.createEmptyBorder(18, 18, 8, 18));
        add(heading, BorderLayout.NORTH);

        String[] columns = {
            "Order ID", "Date", "Status", "Subtotal", "Final Amount"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable orderTable = new JTable(tableModel);
        orderTable.setRowHeight(30);
        orderTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JScrollPane scrollPane = new JScrollPane(orderTable);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(0, 15, 0, 15));
        add(scrollPane, BorderLayout.CENTER);

        JButton detailsButton = new JButton("View Order Details");
        JButton closeButton = new JButton("Close");

        detailsButton.addActionListener(e -> {
            int selectedRow = orderTable.getSelectedRow();

            if (selectedRow < 0) {
                JOptionPane.showMessageDialog(
                    this,
                    "Please select an order first.",
                    "No Order Selected",
                    JOptionPane.INFORMATION_MESSAGE
                );
                return;
            }

            int orderId = (int) tableModel.getValueAt(selectedRow, 0);
            showOrderDetails(orderId);
        });

        closeButton.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(detailsButton);
        buttons.add(closeButton);
        buttons.setBorder(BorderFactory.createEmptyBorder(5, 12, 12, 12));

        add(buttons, BorderLayout.SOUTH);

        loadOrders();
    }

    private void loadOrders() {
        try {
            List<Order> orders =
                orderDAO.getOrdersByUserId(SessionManager.getCurrentUserId());

            tableModel.setRowCount(0);

            for (Order order : orders) {
                tableModel.addRow(new Object[] {
                    order.getId(),
                    order.getCreatedAt() == null
                        ? "N/A"
                        : order.getCreatedAt().toString(),
                    order.getOrderStatus(),
                    order.getFormattedSubtotal(),
                    order.getFormattedFinalPayable()
                });
            }

            if (orders.isEmpty()) {
                JOptionPane.showMessageDialog(
                    this,
                    "You have not placed any orders yet.",
                    "Order History",
                    JOptionPane.INFORMATION_MESSAGE
                );
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(
                this,
                "Could not load order history:\n" + ex.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void showOrderDetails(int orderId) {
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            if ((int) tableModel.getValueAt(row, 0) == orderId) {
                StringBuilder details = new StringBuilder();
                details.append("Order #").append(orderId).append("\n\n");

                try {
                    List<Order> orders =
                        orderDAO.getOrdersByUserId(SessionManager.getCurrentUserId());

                    for (Order order : orders) {
                        if (order.getId() == orderId) {
                            details.append("Status: ")
                                .append(order.getOrderStatus()).append("\n")
                                .append("Subtotal: ")
                                .append(order.getFormattedSubtotal()).append("\n")
                                .append("Product discount: ")
                                .append(order.getFormattedProductDiscount()).append("\n")
                                .append("Coupon discount: ")
                                .append(order.getFormattedCouponDiscount()).append("\n")
                                .append("Tax: ")
                                .append(order.getFormattedTax()).append("\n")
                                .append("Delivery: ")
                                .append(order.getFormattedDelivery()).append("\n")
                                .append("Final payable: ")
                                .append(order.getFormattedFinalPayable()).append("\n\n")
                                .append("Items:\n");

                            List<OrderItem> items = order.getItems();

                            if (items != null) {
                                for (OrderItem item : items) {
                                    details.append("• Product ID: ")
                                        .append(item.getProductId())
                                        .append(" | Quantity: ")
                                        .append(item.getQuantity())
                                        .append(" | Total: ")
                                        .append(item.getLineTotal())
                                        .append("\n");
                                }
                            }

                            break;
                        }
                    }

                    JOptionPane.showMessageDialog(
                        this,
                        details.toString(),
                        "Order Details",
                        JOptionPane.INFORMATION_MESSAGE
                    );

                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(
                        this,
                        "Could not load order details:\n" + ex.getMessage(),
                        "Database Error",
                        JOptionPane.ERROR_MESSAGE
                    );
                }

                return;
            }
        }
    }
}
