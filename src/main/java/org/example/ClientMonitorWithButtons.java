package org.example;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableCellEditor;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.FileOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ClientMonitorWithButtons extends JFrame {

    private ClientTableModel tableModel;
    private JTable clientTable;
    private JTextField textFieldClientName;
    private JTextField textFieldSetTime;
    private JTextField textFieldAmount;
    private JLabel totalLabel;
    private BigDecimal totalSum = BigDecimal.ZERO;

    public ClientMonitorWithButtons() {
        setTitle("Монитор клиентов с таймерами");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);

        // Модель таблицы
        tableModel = new ClientTableModel();
        clientTable = new JTable(tableModel);
        clientTable.setRowHeight(40);
        clientTable.setFont(new Font("Monospaced", Font.PLAIN, 12));
        clientTable.setRowSelectionAllowed(false);

// Создаём кастомный рендер для таблицы
        clientTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

                // Получаем клиента для текущей строки
                Client client = tableModel.getClientAt(row);

                if (!isSelected) {
                    // Цвет фона в зависимости от статуса
                    if (client.isRunning()) {
                        c.setBackground(new Color(200, 255, 200)); // Светло-зелёный (работает)
                    } else if (client.getRemainingSeconds() <= 0) {
                        c.setBackground(new Color(255, 200, 200)); // Светло-красный (время вышло)
                    } else {
                        c.setBackground(new Color(255, 255, 200)); // Светло-жёлтый (ожидает)
                    }

                    // Цвет текста
                    if (client.getRemainingSeconds() <= 0) {
                        c.setForeground(Color.RED);
                    } else {
                        c.setForeground(Color.BLACK);
                    }
                } else {
                    // Для выбранной строки
                    c.setBackground(table.getSelectionBackground());
                    c.setForeground(table.getSelectionForeground());
                }

                return c;
            }
        });

        // Настройка колонок с кнопками
        clientTable.getColumn("Старт").setCellRenderer(new ButtonRenderer());
        clientTable.getColumn("Старт").setCellEditor(new ButtonEditor("Старт"));
        clientTable.getColumn("Стоп").setCellRenderer(new ButtonRenderer());
        clientTable.getColumn("Стоп").setCellEditor(new ButtonEditor("Стоп"));
        clientTable.getColumn("Продлить").setCellRenderer(new ButtonRenderer());
        clientTable.getColumn("Продлить").setCellEditor(new ButtonEditor("Продлить"));

        // Панель ввода
        JPanel inputPanel = createInputPanel();

        // Таблица
        JScrollPane scrollPane = new JScrollPane(clientTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Список клиентов"));

        // Нижняя панель
        JPanel bottomPanel = createBottomPanel();

        // Компоновка
        setLayout(new BorderLayout());
        add(inputPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);


    }

    private JPanel createInputPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Имя клиента:"), gbc);
        gbc.gridx = 1;
        textFieldClientName = new JTextField(15);
        panel.add(textFieldClientName, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Время (мин):"), gbc);
        gbc.gridx = 1;
        textFieldSetTime = new JTextField(15);
        panel.add(textFieldSetTime, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel("Сумма (руб):"), gbc);
        gbc.gridx = 1;
        textFieldAmount = new JTextField(15);
        panel.add(textFieldAmount, gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JButton addButton = new JButton("Добавить клиента");
        addButton.addActionListener(e -> addClient());
        panel.add(addButton, gbc);

        return panel;
    }

    private JPanel createBottomPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        panel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0; gbc.gridy = 0;
        JButton addButton = new JButton("Выгрузить в Excel");
        addButton.addActionListener(e -> extractToExcel());
        panel.add(addButton, gbc);
        gbc.gridx = 0; gbc.gridy = 1;
        JLabel totalTextLabel = new JLabel("Всего:");
        totalTextLabel.setFont(new Font("Arial", Font.BOLD, 14));
        totalLabel = new JLabel("0.00 руб.");
        totalLabel.setFont(new Font("Arial", Font.BOLD, 14));

        panel.add(totalTextLabel);
        panel.add(totalLabel);

        return panel;
    }

        private void extractToExcel() {
            if (tableModel.getRowCount() == 0) {
                JOptionPane.showMessageDialog(this, "Нет данных для выгрузки!");
                return;
            }

            try {
                Workbook workbook = new XSSFWorkbook();
                Sheet sheet = workbook.createSheet("Клиенты");

                // Заголовки
                Row headerRow = sheet.createRow(0);
                String[] columns = {"№", "Имя", "Время начала", "Минуты", "Сумма", "Осталось", "Статус"};
                for (int i = 0; i < columns.length; i++) {
                    headerRow.createCell(i).setCellValue(columns[i]);
                }

                // Данные
                for (int i = 0; i < tableModel.getRowCount(); i++) {
                    Row row = sheet.createRow(i + 1);
                    Client client = tableModel.getClientAt(i);

                    row.createCell(0).setCellValue(i + 1);
                    row.createCell(1).setCellValue(client.getName());
                    row.createCell(2).setCellValue(client.getBeginTimeFormatted());
                    row.createCell(3).setCellValue(client.getMinutes());
                    row.createCell(4).setCellValue(client.getCash().doubleValue());
                    row.createCell(5).setCellValue(client.getFormattedRemainingTime());
                    row.createCell(6).setCellValue(client.isRunning() ? "В работе" : "Ожидает");
                }

                // Автоширина
                for (int i = 0; i < columns.length; i++) {
                    sheet.autoSizeColumn(i);
                }

                // Сохраняем в папку с программой
                String fileName = "clients_" +
                        LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) +
                        ".xlsx";

                try (FileOutputStream fileOut = new FileOutputStream(fileName)) {
                    workbook.write(fileOut);
                    JOptionPane.showMessageDialog(this,
                            "Файл сохранён: " + fileName);
                }

                workbook.close();

            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Ошибка: " + e.getMessage());
            }
        }

    private void addClient() {
        String name = textFieldClientName.getText().trim();
        String timeStr = textFieldSetTime.getText().trim();
        String cashStr = textFieldAmount.getText().trim();

        if (name.isEmpty() || timeStr.isEmpty() || cashStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Заполните все поля!");
            return;
        }

        try {
            Client client = new Client();
            client.setName(name);
            client.setBeginTime(LocalDateTime.now());
            client.setMinutes(timeStr);
            client.setCash(cashStr);

            tableModel.addClient(client);
            totalSum = totalSum.add(client.getCash());
            totalLabel.setText(String.format("%.2f руб.", totalSum));

            textFieldClientName.setText("");
            textFieldSetTime.setText("");
            textFieldAmount.setText("");

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Ошибка: " + ex.getMessage());
        }
    }

    private void startTimerForClient(int row) {
        Client client = tableModel.getClientAt(row);
        client.setBeginTime(LocalDateTime.now());
        if (!client.isRunning()) {
            client.startTimer();
            tableModel.fireTableRowsUpdated(row, row);
            new TimerThread(client, row).start();
        }
    }

    private void stopTimerForClient(int row) {
        Client client = tableModel.getClientAt(row);
        if (client.isRunning()) {
            client.stopTimer();
            tableModel.fireTableRowsUpdated(row, row);
        }
    }

    private void continueClientTime(int row, String minutesToPlus, String cashToPlus){
        Client client = tableModel.getClientAt(row);

        long currentClientTimeSec = client.getRemainingSeconds();
        long minutes = Long.parseLong(minutesToPlus);
        long newTime = (currentClientTimeSec + (minutes * 60))/60;
        client.setMinutes(newTime+"");
        BigDecimal currentCash = client.getCash();
        BigDecimal addCash = new BigDecimal(cashToPlus);
        BigDecimal newCash = currentCash.add(addCash);
        client.setCash(newCash.toString());
        tableModel.fireTableRowsUpdated(row, row);
        totalSum = totalSum.add(addCash);
        totalLabel.setText(String.format("%.2f руб.", totalSum));
    }

    // Поток для обновления таймера
    class TimerThread extends Thread {
        private Client client;
        private int row;

        public TimerThread(Client client, int row) {
            this.client = client;
            this.row = row;
        }

        @Override
        public void run() {
            while (client.isRunning() && client.getRemainingSeconds() > 0) {
                try {
                    Thread.sleep(1000);
                    client.decrementSeconds();
                    SwingUtilities.invokeLater(() -> {
                        tableModel.fireTableRowsUpdated(row, row);
                        if (client.getRemainingSeconds() <= 0) {
                            client.setRunning(false);
                            tableModel.fireTableRowsUpdated(row, row);
                        }
                    });
                } catch (InterruptedException e) {
                    break;
                }
            }
        }
    }

    // Модель таблицы
    class ClientTableModel extends AbstractTableModel {
        private List<Client> clients = new ArrayList<>();
        private String[] columns = {"Имя", "Время начала", "Оплачено", "Осталось", "Статус", "Старт", "Стоп", "Продлить"};

        public void addClient(Client client) {
            clients.addFirst(client);
            fireTableRowsInserted(clients.size() - 1, clients.size() - 1);
        }

        public Client getClientAt(int row) {
            return clients.get(row);
        }

        @Override
        public int getRowCount() { return clients.size(); }

        @Override
        public int getColumnCount() { return columns.length; }

        @Override
        public String getColumnName(int column) { return columns[column]; }

        @Override
        public Object getValueAt(int row, int column) {
            Client client = clients.get(row);
            switch (column) {
                case 0: return client.getName();
                case 1: return client.getBeginTimeFormatted();
                case 2: return String.format("%.2f руб.", client.getCash());
                case 3: return client.getFormattedRemainingTime();
                case 4: return client.isRunning() ? "▶ В работе" : "⏸ Остановлен";
                case 5: return "▶ Старт";
                case 6: return "⏸ Стоп";
                case 7: return " + Продлить";
                default: return "";
            }
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return column >= 5;
        }
    }

    // Рендер кнопок
    class ButtonRenderer extends JButton implements TableCellRenderer {
        public ButtonRenderer() {
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int column) {
            setText(value == null ? "" : value.toString());
            return this;
        }
    }

    // Редактор кнопок
    class ButtonEditor extends AbstractCellEditor implements TableCellEditor {
        private JButton button;
        private int currentRow;
        private String buttonType;

        public ButtonEditor(String buttonType) {
            this.buttonType = buttonType;
            button = new JButton();
            button.addActionListener(e -> {
                if (buttonType.equals("Старт")) {
                    startTimerForClient(currentRow);
                } else if (buttonType.equals("Стоп")) {
                    stopTimerForClient(currentRow);
                } else if(buttonType.equals("Продлить")){
                    // Простое поле ввода
                    String time = JOptionPane.showInputDialog(this, "Введите время продления:");
                    if (time != null && !time.trim().isEmpty()) {
                        String cash = JOptionPane.showInputDialog(this, "Введите сумму:");
                        if (cash != null && !cash.trim().isEmpty()) {
                            textFieldClientName.setText(cash);
                        }
                        continueClientTime(currentRow, time, cash);
                    }

                }
                fireEditingStopped();
            });
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                                                     boolean isSelected, int row, int column) {
            currentRow = row;
            button.setText(value == null ? "" : value.toString());
            return button;
        }

        @Override
        public Object getCellEditorValue() {
            return buttonType;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ClientMonitorWithButtons().setVisible(true));
    }
}
