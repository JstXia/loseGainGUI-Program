import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class Main {
    private static double dailyCalories = 0;
    private static double calorieGoal = 2000;
    private static JProgressBar progressBar;
    private static DefaultTableModel tableModel;
    private static JTable table;

    private static String currentDate = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
    private static String LOG_FILE = "log_" + currentDate + ".txt";

    private static JPanel calendarPanel;
    private static JLabel monthLabel, selectedDateLabel;
    private static Calendar calendar = Calendar.getInstance();

    // --- Track meals added for current day ---
    private static boolean hasBreakfast = false;
    private static boolean hasLunch = false;
    private static boolean hasDinner = false;

    public static void main(String[] args) {
        JFrame frame = new JFrame("🍽️ Daily Food Tracker");
        frame.setSize(1350, 800);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(false);

        JPanel panel = new JPanel();
        panel.setBackground(Color.darkGray);
        panel.setLayout(null);

        // --- LABELS ---
        JLabel enter_food = label("Enter Food:", 10, 35);
        JLabel enter_weight = label("Enter Weight (g):", 10, 65);
        JLabel enter_mealType = label("Meal Type:", 10, 95);
        JLabel enter_portion = label("Portion Size:", 10, 125);
        JLabel calorieGoalLabel = label("Calorie Goal:", 10, 160);
        JLabel dateLabel = label("Selected Date:", 10, 200);

        selectedDateLabel = new JLabel(currentDate);
        selectedDateLabel.setForeground(Color.orange);
        selectedDateLabel.setBounds(130, 200, 150, 20);

        // --- INPUTS ---
        JTextField foodEntry = new JTextField();
        foodEntry.setBounds(130, 35, 120, 20);

        JTextField weightEntry = new JTextField();
        weightEntry.setBounds(130, 65, 120, 20);

        JComboBox<String> mealType = new JComboBox<>(new String[]{"Breakfast", "Lunch", "Dinner", "Snack", "Midnight Snack"});
        mealType.setBounds(130, 95, 120, 20);

        JComboBox<String> portionSize = new JComboBox<>(new String[]{"Small", "Medium", "Large"});
        portionSize.setBounds(130, 125, 120, 20);

        JTextField goalEntry = new JTextField(String.valueOf((int) calorieGoal));
        goalEntry.setBounds(130, 160, 120, 20);

        // --- EMBEDDED CALENDAR PANEL ---
        JPanel calendarContainer = new JPanel();
        calendarContainer.setLayout(new BorderLayout());
        calendarContainer.setBounds(10, 240, 300, 250);
        calendarContainer.setBackground(Color.white);
        calendarContainer.setBorder(BorderFactory.createLineBorder(Color.gray));

        JPanel header = new JPanel(new BorderLayout());
        JButton prevBtn = new JButton("<");
        JButton nextBtn = new JButton(">");
        monthLabel = new JLabel("", SwingConstants.CENTER);
        header.add(prevBtn, BorderLayout.WEST);
        header.add(monthLabel, BorderLayout.CENTER);
        header.add(nextBtn, BorderLayout.EAST);

        calendarPanel = new JPanel(new GridLayout(0, 7));
        calendarContainer.add(header, BorderLayout.NORTH);
        calendarContainer.add(calendarPanel, BorderLayout.CENTER);

        prevBtn.addActionListener(e -> {
            calendar.add(Calendar.MONTH, -1);
            updateCalendar();
        });

        nextBtn.addActionListener(e -> {
            calendar.add(Calendar.MONTH, 1);
            updateCalendar();
        });

        // --- PROGRESS BAR ---
        progressBar = new JProgressBar(0, (int) calorieGoal);
        progressBar.setBounds(10, 510, 240, 25);
        progressBar.setStringPainted(true);
        progressBar.setForeground(Color.green);

        // --- TABLE ---
        String[] columns = {"Food", "Weight (g)", "Portion", "Meal", "Calories (kcal)"};
        tableModel = new DefaultTableModel(columns, 0);
        table = new JTable(tableModel);
        table.setEnabled(false);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBounds(450, 35, 850, 700);

        // --- LOAD TODAY’S LOG ---
        loadDailyLog();

        // --- SUBMIT BUTTON ---
        JButton submitBtn = new JButton("Add Entry");
        submitBtn.setBounds(130, 550, 120, 25);
        submitBtn.addActionListener(e -> {
            String food = foodEntry.getText().trim();
            String weightText = weightEntry.getText().trim();
            String meal = mealType.getSelectedItem().toString();
            String portion = portionSize.getSelectedItem().toString();

            if (food.isEmpty() || weightText.isEmpty()) {
                JOptionPane.showMessageDialog(null, "Please fill in all fields!", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            double weight;
            try {
                weight = Double.parseDouble(weightText);
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(null, "Please enter a valid weight!", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // --- Automatic calorie calculation ---
            double calories = weight * 2; // Simple weight-based rule

            // --- One meal per day logic ---
            if (meal.equals("Breakfast") && hasBreakfast) {
                JOptionPane.showMessageDialog(null, "You've already had Breakfast today! Moving to the next day...");
                moveToNextDay();
                return;
            } else if (meal.equals("Lunch") && hasLunch) {
                JOptionPane.showMessageDialog(null, "You've already had Lunch today! Moving to the next day...");
                moveToNextDay();
                return;
            } else if (meal.equals("Dinner") && hasDinner) {
                JOptionPane.showMessageDialog(null, "You've already had Dinner today! Moving to the next day...");
                moveToNextDay();
                return;
            }

            if (meal.equals("Breakfast")) hasBreakfast = true;
            if (meal.equals("Lunch")) hasLunch = true;
            if (meal.equals("Dinner")) hasDinner = true;

            dailyCalories += calories;
            Object[] row = {capitalize(food), weight, portion, meal, String.format("%.1f", calories)};
            tableModel.addRow(row);

            String entry = String.join(",", capitalize(food), String.valueOf(weight), portion, meal, String.format("%.1f", calories)) + "\n";
            saveToFile(entry);
            updateProgressBar();

            if (hasBreakfast && hasLunch && hasDinner) {
                JOptionPane.showMessageDialog(null, "You've completed Breakfast, Lunch, and Dinner! Moving to next day.");
                moveToNextDay();
            }

            foodEntry.setText("");
            weightEntry.setText("");
        });

        // --- SET GOAL BUTTON ---
        JButton setGoalBtn = new JButton("Set Goal");
        setGoalBtn.setBounds(10, 550, 100, 25);
        setGoalBtn.addActionListener(e -> {
            try {
                calorieGoal = Double.parseDouble(goalEntry.getText());
                progressBar.setMaximum((int) calorieGoal);
                updateProgressBar();
                JOptionPane.showMessageDialog(null, "Goal updated successfully!");
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(null, "Invalid goal input!");
            }
        });

        // --- ADD COMPONENTS ---
        panel.add(enter_food); panel.add(foodEntry);
        panel.add(enter_weight); panel.add(weightEntry);
        panel.add(enter_mealType); panel.add(mealType);
        panel.add(enter_portion); panel.add(portionSize);
        panel.add(calorieGoalLabel); panel.add(goalEntry);
        panel.add(dateLabel); panel.add(selectedDateLabel);
        panel.add(calendarContainer);
        panel.add(progressBar);
        panel.add(submitBtn);
        panel.add(setGoalBtn);
        panel.add(scrollPane);

        frame.add(panel);
        updateCalendar();
        frame.setVisible(true);
    }

    // --- Moves to the next calendar day ---
    private static void moveToNextDay() {
        calendar.add(Calendar.DAY_OF_MONTH, 1);
        currentDate = new SimpleDateFormat("yyyy-MM-dd").format(calendar.getTime());
        LOG_FILE = "log_" + currentDate + ".txt";
        selectedDateLabel.setText(currentDate);
        hasBreakfast = false;
        hasLunch = false;
        hasDinner = false;
        loadDailyLog();
        updateCalendar();
    }

    // --- Calendar Update Method ---
    private static void updateCalendar() {
        calendarPanel.removeAll();

        String[] days = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
        for (String d : days) {
            JLabel lbl = new JLabel(d, SwingConstants.CENTER);
            lbl.setFont(new Font("Arial", Font.BOLD, 12));
            calendarPanel.add(lbl);
        }

        Calendar temp = (Calendar) calendar.clone();
        temp.set(Calendar.DAY_OF_MONTH, 1);
        int startDay = temp.get(Calendar.DAY_OF_WEEK);
        int maxDays = temp.getActualMaximum(Calendar.DAY_OF_MONTH);

        for (int i = 1; i < startDay; i++) calendarPanel.add(new JLabel(""));

        int currentYear = calendar.get(Calendar.YEAR);
        int currentMonth = calendar.get(Calendar.MONTH);

        for (int d = 1; d <= maxDays; d++) {
            JButton dayBtn = new JButton(String.valueOf(d));
            dayBtn.setFocusPainted(false);
            dayBtn.setBackground(Color.white);

            Calendar today = Calendar.getInstance();
            if (today.get(Calendar.YEAR) == currentYear &&
                    today.get(Calendar.MONTH) == currentMonth &&
                    today.get(Calendar.DAY_OF_MONTH) == d) {
                dayBtn.setBackground(Color.orange);
            }

            dayBtn.addActionListener(e -> {
                int day = Integer.parseInt(dayBtn.getText());
                String dateStr = String.format("%04d-%02d-%02d", currentYear, currentMonth + 1, day);
                currentDate = dateStr;
                LOG_FILE = "log_" + currentDate + ".txt";
                selectedDateLabel.setText(currentDate);
                loadDailyLog();
            });

            calendarPanel.add(dayBtn);
        }

        monthLabel.setText(new SimpleDateFormat("MMMM yyyy").format(calendar.getTime()));
        calendarPanel.revalidate();
        calendarPanel.repaint();
    }

    // --- Helpers ---
    private static JLabel label(String text, int x, int y) {
        JLabel label = new JLabel(text);
        label.setForeground(Color.white);
        label.setBounds(x, y, 120, 20);
        return label;
    }

    private static void saveToFile(String text) {
        try (FileWriter fw = new FileWriter(LOG_FILE, true)) {
            fw.write(text);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void loadDailyLog() {
        if (tableModel != null) tableModel.setRowCount(0);
        dailyCalories = 0;
        hasBreakfast = false;
        hasLunch = false;
        hasDinner = false;

        File file = new File(LOG_FILE);
        if (file.exists()) {
            try (Scanner scanner = new Scanner(file)) {
                while (scanner.hasNextLine()) {
                    String[] parts = scanner.nextLine().split(",");
                    if (parts.length == 5) {
                        tableModel.addRow(parts);
                        dailyCalories += Double.parseDouble(parts[4]);

                        String meal = parts[3];
                        if (meal.equals("Breakfast")) hasBreakfast = true;
                        if (meal.equals("Lunch")) hasLunch = true;
                        if (meal.equals("Dinner")) hasDinner = true;
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        updateProgressBar();
    }

    private static void updateProgressBar() {
        if (progressBar != null) {
            progressBar.setValue((int) dailyCalories);
            progressBar.setString((int) dailyCalories + " / " + (int) calorieGoal + " kcal");
        }
    }

    private static String capitalize(String text) {
        if (text == null || text.isEmpty()) return text;
        return text.substring(0, 1).toUpperCase() + text.substring(1);
    }
}
