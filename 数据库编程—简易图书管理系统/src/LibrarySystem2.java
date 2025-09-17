import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Vector;

public class LibrarySystem2 {
    private static final String DB_URL = "jdbc:mysql://localhost:3306/lib";
    private static final String USERNAME = "root";
    private static final String PASSWORD = "123456";

    private JFrame mainFrame;
    private JTabbedPane tabbedPane;
    private JPanel searchPanel, borrowPanel, returnPanel, bookManagePanel, readerManagePanel, readerRecordPanel;
    private JTable resultTable, bookManageTable, readerManageTable;
    private DefaultTableModel tableModel, bookManageModel, readerManageModel;

    // 查询面板控制主键
    private JTextField isbnField, titleField, authorsField, publisherField, pubDateField, typeField;
    private JComboBox<String> sortComboBox;

    // 借书面板控制组件
    private JTextField borrowIsbnField, borrowReaderIdField, borrowTitleField;
    private JTextArea borrowInfoArea;

    private Connection conn;

    public LibrarySystem2(){
        try{
            conn = DriverManager.getConnection(DB_URL, USERNAME, PASSWORD);
        }
        catch (SQLException e){
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "数据库连接失败" + e.getNextException());
            System.exit(1);
        }

        initializeUI();
    }

    private void initializeUI(){
        mainFrame = new JFrame("图书馆系统");
        mainFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        mainFrame.setSize(800, 600);
        mainFrame.setLocationRelativeTo(null);

        tabbedPane = new JTabbedPane();

        // 1. 图书查询面板
        createSearchPanel();

        // 2. 借书面板查询
        createBorrowPanel();

        // 3. 还书面板
        createReturnPanel();

        // 4. 图书管理面板
        createBookManagePanel();

        // 5. 读者管理面板
        createReaderManagePanel();

        // 6. 读者借阅记录查询面板
        createReaderRecordPanel();

        mainFrame.add(tabbedPane);
        mainFrame.setVisible(true);
    }

    // 查询面板
    private void createSearchPanel(){
        searchPanel = new JPanel(new BorderLayout(10,10));
        searchPanel.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));

        // 查询条件面板
        JPanel conditionPanel = new JPanel(new GridLayout(6, 2, 5, 5));
        conditionPanel.add(new JLabel("ISBN: "));
        isbnField = new JTextField();
        conditionPanel.add(isbnField);

        conditionPanel.add(new JLabel("书名: "));
        titleField = new JTextField();
        conditionPanel.add(titleField);

        conditionPanel.add(new JLabel("作者: "));
        authorsField = new JTextField();
        conditionPanel.add(authorsField);

        conditionPanel.add(new JLabel("出版社: "));
        publisherField = new JTextField();
        conditionPanel.add(publisherField);

        conditionPanel.add(new JLabel("出版日期(YYYY-MM-DD): "));
        pubDateField = new JTextField();
        conditionPanel.add(pubDateField);

        conditionPanel.add(new JLabel("类型: "));
        typeField = new JTextField();
        conditionPanel.add(typeField);

        // 排序和按钮面板
        JPanel sortPanel = new JPanel();
        sortPanel.add(new JLabel("排序方式: "));
        sortComboBox = new JComboBox<>(new String[]{"无", "ISBN", "书名", "作者", "出版日期",  "类型"});
        sortPanel.add(sortComboBox);

        JButton searchButton = new JButton("查询");
        searchButton.addActionListener(e -> searchBooks());
        sortPanel.add(searchButton);

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(conditionPanel, BorderLayout.CENTER);
        topPanel.add(sortPanel, BorderLayout.SOUTH);
        searchPanel.add(topPanel, BorderLayout.NORTH);

        // 结果表格
        tableModel = new DefaultTableModel(new Object[]{"ISBN", "书名", "作者", "出版社", "版次", "出版日期", "类型"}, 0);
        resultTable = new JTable(tableModel) {
            @Override
            public boolean isCellEditable(int row, int column) {
                // 所有单元格都不可编辑
                return false;
            }
        };
        searchPanel.add(new JScrollPane(resultTable), BorderLayout.CENTER);
        tabbedPane.addTab("图书查询", searchPanel);
    }
    private void searchBooks(){
        String isbn = isbnField.getText().trim();
        String title = titleField.getText().trim();
        String authors = authorsField.getText().trim();
        String publisher = publisherField.getText().trim();
        String pubDate = pubDateField.getText().trim();
        String type = typeField.getText().trim();
        String sortBy = (String) sortComboBox.getSelectedItem();

        StringBuilder sql = new StringBuilder("SELECT * FROM Books WHERE 1=1");
        if(!isbn.isEmpty()) sql.append(" AND ISBN LIKE ?");
        if (!title.isEmpty()) sql.append(" AND Title LIKE ?");
        if (!authors.isEmpty()) sql.append(" AND Authors LIKE ?");
        if (!publisher.isEmpty()) sql.append(" AND Publisher LIKE ?");
        if (!pubDate.isEmpty()) sql.append(" AND PublicationDate = ?");
        if (!type.isEmpty()) sql.append(" AND Type LIKE ?");

        if(!"无".equals(sortBy)){
            sql.append(" ORDER BY ");
            switch (sortBy) {
                case "ISBN": sql.append("ISBN"); break;
                case "书名": sql.append("Title"); break;
                case "作者": sql.append("Authors"); break;
                case "出版日期": sql.append("PublicationDate"); break;
                case "类型": sql.append("Type"); break;
            }
        }

        try(PreparedStatement stmt = conn.prepareStatement(sql.toString())){
            int paramIndex = 1;
            if(!isbn.isEmpty()) stmt.setString(paramIndex++, "%" + isbn + "%");
            if(!title.isEmpty()) stmt.setString(paramIndex++, "%" + title + "%");
            if(!authors.isEmpty()) stmt.setString(paramIndex++, "%" + authors + "%");
            if(!publisher.isEmpty()) stmt.setString(paramIndex++, "%" + publisher + "%");
            if (!pubDate.isEmpty()) stmt.setString(paramIndex++, pubDate);
            if (!type.isEmpty()) stmt.setString(paramIndex++, "%" + type + "%");

            ResultSet rs = stmt.executeQuery();

            //清空表格
            tableModel.setRowCount(0);

            // 填充结果
            while(rs.next()){
                Vector<Object> row = new Vector<>();
                row.add(rs.getString("ISBN"));
                row.add(rs.getString("Title"));
                row.add(rs.getString("Authors"));
                row.add(rs.getString("Publisher"));
                row.add(rs.getInt("EditionNumber"));
                row.add(rs.getDate("PublicationDate"));
                row.add(rs.getString("Type"));
                tableModel.addRow(row);
            }
        }
        catch (SQLException e){
            e.printStackTrace();
            JOptionPane.showMessageDialog(mainFrame, "查询失败" + e.getMessage());
        }
    }

    // 借书面板
    private void createBorrowPanel(){
        borrowPanel = new JPanel(new BorderLayout(10,10));
        borrowPanel.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));

        // 输入区域
        JPanel inputPanel = new JPanel(new GridLayout(3,2,5,5));
        inputPanel.add(new JLabel("ISBN: "));
        borrowIsbnField = new JTextField();
        inputPanel.add(borrowIsbnField);


        inputPanel.add(new JLabel("读者ID: "));
        borrowReaderIdField = new JTextField();
        inputPanel.add(borrowReaderIdField);

        JButton checkButton = new JButton("检查可用性");
        checkButton.addActionListener(e -> checkBookAailability());
        inputPanel.add(checkButton);

        JButton borrowButton = new JButton("借书");
        borrowButton.addActionListener(e -> borrowBook());
        inputPanel.add(borrowButton);

        borrowPanel.add(inputPanel, BorderLayout.NORTH);

        // 信息显示区域
        borrowInfoArea = new JTextArea(8,30);
        borrowInfoArea.setEditable(false);
        borrowInfoArea.setLineWrap(true);
        borrowInfoArea.setBorder(BorderFactory.createTitledBorder("借阅信息"));
        borrowPanel.add(new JScrollPane(borrowInfoArea), BorderLayout.CENTER);

        tabbedPane.addTab("借书", borrowPanel);
    }
    private void checkBookAailability(){
        String isbn = borrowIsbnField.getText().trim();

        if(isbn.isEmpty()){
            JOptionPane.showMessageDialog(mainFrame, "请输入ISBN");
            return;
        }

        try{
            String bookInfo = getBookInfo(isbn);
            if(bookInfo == null){
                borrowInfoArea.setText("未找到ISBN为" + isbn + "的图书");
                return;
            }

            if(isBookBorrowed(isbn)){
                String returnDate = getReturnDate(isbn);
                borrowInfoArea.setText(bookInfo + "\n\n状态: 已借出\n预计归还时间: " + returnDate);
            }
            else {
                borrowInfoArea.setText(bookInfo + "\n\n状态: 可借阅");
            }
        }
        catch (SQLException e){
            e.printStackTrace();
            JOptionPane.showMessageDialog(mainFrame, "查询失败: " + e.getMessage());
        }
    }
    private String getBookInfo(String isbn) throws SQLException{
        String sql = "SELECT Title, Authors, Publisher FROM Books WHERE ISBN = ?";
        try(PreparedStatement stmt = conn.prepareStatement(sql)){
            stmt.setString(1, isbn);
            ResultSet rs = stmt.executeQuery();
            if(rs.next()){
                return "书名: " + rs.getString("Title") + "\n" +
                        "作者: " + rs.getString("Authors") + "\n" +
                        "出版社: " + rs.getString("Publisher");
            }
            return null;
        }
    }
    private boolean isBookBorrowed(String isbn) throws SQLException{
        String sql = "SELECT 1 FROM Record WHERE ISBN = ? AND ReturnDate IS NULL";
        try(PreparedStatement stmt = conn.prepareStatement(sql)){
            stmt.setString(1, isbn);
            ResultSet rs = stmt.executeQuery();
            return rs.next();
        }
    }
    private String getReturnDate(String isbn) throws SQLException{
        String sql = "SELECT BorrowingDate FROM Record WHERE ISBN = ? AND ReturnDate IS NULL";
        try(PreparedStatement stmt = conn.prepareStatement(sql)){
            stmt.setString(1, isbn);
            ResultSet rs = stmt.executeQuery();
            if(rs.next()){
                java.util.Date borrowingDate = rs.getDate("BorrowingDate");
                long returnTime = borrowingDate.getTime() + 30L * 24 * 60* 60 * 1000;
                return new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date(returnTime));
            }
            return "未知";
        }
    }
    private void borrowBook(){
        String isbn = borrowIsbnField.getText().trim();
        String readerIdstr = borrowReaderIdField.getText().trim();

        if(isbn.isEmpty() || readerIdstr.isEmpty()){
            JOptionPane.showMessageDialog(mainFrame, "请输入ISBN和读者ID");
            return;
        }

        try{
            int readerId = Integer.parseInt(readerIdstr);

            if(!bookExists(isbn)){
                JOptionPane.showMessageDialog(mainFrame, "该ISBN的图书不存在");
                return;
            }
            if(!readerExists(readerId)){
                JOptionPane.showMessageDialog(mainFrame, "该读者ID不存在");
                return;
            }
            if(isBookBorrowed(isbn)){
                String returnDate = getReturnDate(isbn);
                JOptionPane.showMessageDialog(mainFrame, "该书已被借出，归还时间" +returnDate);
                return;
            }

            int borrowedCount = getBorrowedCount(readerId);
            int limit = getReaderLimit(readerId);

            if(borrowedCount >= limit){
                JOptionPane.showMessageDialog(mainFrame, "已超过您的最大借阅数目(已借" + borrowedCount + "/" + limit + ")");
                return;
            }

            // 执行借书操作
            String currentDate = new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
            String sql = "INSERT INTO Record (ISBN, ReaderID, BorrowingDate) VALUES (?, ?, ?)";

            try(PreparedStatement stmt = conn.prepareStatement(sql)){
                stmt.setString(1, isbn);
                stmt.setInt(2, readerId);
                stmt.setString(3, currentDate);
                stmt.executeUpdate();

                // 显示借阅成功信息
                String bookTitle = getBookTitle(isbn);
                String readerName = getReaderName(readerId);
                borrowInfoArea.setText(
                        "借书成功!\n\n" +
                                "书名: " + bookTitle + "\n" +
                                "读者: " + readerName + "\n" +
                                "借阅时间: " + currentDate + "\n" +
                                "应还日期: " + calculationDueDate(currentDate) + "\n" +
                                "当前借阅: " + (borrowedCount + 1) + "/" + limit
                );

                borrowIsbnField.setText("");
                borrowReaderIdField.setText("");
            }
            catch (NumberFormatException e){
                JOptionPane.showMessageDialog(mainFrame, "读者ID必须是数字");
            }
        }
        catch (SQLException e){
            e.printStackTrace();
            JOptionPane.showMessageDialog(mainFrame, "借书失败" + e.getMessage());
        }

    }
    private boolean bookExists(String isbn) throws SQLException{
        String sql = "SELECT 1 FROM Books WHERE ISBN = ?";
        try(PreparedStatement stmt = conn.prepareStatement(sql)){
            stmt.setString(1, isbn);
            ResultSet rs = stmt.executeQuery();
            return rs.next();
        }
    }
    private boolean readerExists(int readerID) throws SQLException{
        String sql = "SELECT 1 FROM Reader WHERE ReaderID = ?";
        try(PreparedStatement stmt = conn.prepareStatement(sql)){
            stmt.setInt(1, readerID);
            ResultSet rs = stmt.executeQuery();
            return rs.next();
        }
    }
    private int getBorrowedCount(int readerId) throws SQLException{
        String sql = "SELECT COUNT(*) AS count FROM Record WHERE ReaderID = ? AND ReturnDate IS NULL";
        try(PreparedStatement stmt = conn.prepareStatement(sql)){
            stmt.setInt(1, readerId);
            ResultSet rs = stmt.executeQuery();
            return rs.next() ? rs.getInt("count") : 0;
        }
    }
    private int getReaderLimit(int readerId) throws SQLException{
        String sql = "SELECT Limits FROM Reader WHERE ReaderID = ?";
        try(PreparedStatement stmt = conn.prepareStatement(sql)){
            stmt.setInt(1, readerId);
            ResultSet rs = stmt.executeQuery();
            return rs.next() ? rs.getInt("Limits") : 0;
        }
    }
    private String getBookTitle(String isbn) throws SQLException{
        String sql = "SELECT Title FROM Books WHERE ISBN = ?";
        try(PreparedStatement stmt = conn.prepareStatement(sql)){
            stmt.setString(1, isbn);
            ResultSet rs = stmt.executeQuery();
            return rs.next() ? rs.getString("Title") : "未知";
        }
    }
    private String getReaderName(int readerId) throws SQLException{
        String sql = "SELECT FirstName, LastName FROM Reader WHERE ReaderID = ?";
        try(PreparedStatement stmt = conn.prepareStatement(sql)){
            stmt.setInt(1, readerId);
            ResultSet rs = stmt.executeQuery();
            return rs.next() ? rs.getString("FirstName") + rs.getString("LastName") : "未知";
        }
    }
    private String calculationDueDate(String borrowDate){
        try{
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM--dd");
            java.util.Date date = sdf.parse(borrowDate);
            Calendar cal = Calendar.getInstance();
            cal.setTime(date);
            cal.add(Calendar.DAY_OF_MONTH, 30); // 借期30天
            return sdf.format(cal.getTime());
        }
        catch (Exception e){
            return "未知";
        }
    }

    // 还书面板
    private void createReturnPanel() {
        returnPanel = new JPanel(new BorderLayout(10, 10));
        returnPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // 输入区域
        JPanel inputPanel = new JPanel(new GridLayout(2, 2, 5, 5));
        inputPanel.add(new JLabel("ISBN: "));
        JTextField returnIsbnField = new JTextField();
        inputPanel.add(returnIsbnField);

        JButton checkReturnButton = new JButton("查询借阅记录");
        checkReturnButton.addActionListener(e -> checkBorrowRecord(
                returnIsbnField.getText().trim()
        ));
        inputPanel.add(checkReturnButton);

        JButton returnButton = new JButton("还书");
        returnButton.addActionListener(e -> returnBook(
                returnIsbnField.getText().trim()
        ));
        inputPanel.add(returnButton);

        returnPanel.add(inputPanel, BorderLayout.NORTH);

        // 信息显示区域
        JTextArea returnInfoArea = new JTextArea(8, 30);
        returnInfoArea.setEditable(false);
        returnInfoArea.setLineWrap(true);
        returnInfoArea.setBorder(BorderFactory.createTitledBorder("还书信息"));
        returnPanel.add(new JScrollPane(returnInfoArea), BorderLayout.CENTER);

        tabbedPane.addTab("还书", returnPanel);
    }
    private void checkBorrowRecord(String isbn) {
        if (isbn.isEmpty()) {
            JOptionPane.showMessageDialog(mainFrame, "请输入ISBN");
            return;
        }

        try {

            String sql = "SELECT r.BorrowingDate, b.Title " +
                    "FROM Record r JOIN Books b ON r.ISBN = b.ISBN " +
                    "WHERE r.ISBN = ? AND r.ReturnDate IS NULL";

            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, isbn);
                ResultSet rs = stmt.executeQuery();

                if (rs.next()) {
                    String borrowingDate = rs.getString("BorrowingDate");
                    String title = rs.getString("Title");

                    String dueDate = calculateDueDate(borrowingDate);
                    String currentDate = new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());

                    String message = "书名: " + title + "\n" +
                            "借阅日期: " + borrowingDate + "\n" +
                            "应还日期: " + dueDate + "\n" +
                            "当前日期: " + currentDate + "\n\n";

                    if (currentDate.compareTo(dueDate) > 0) {
                        long daysOverdue = calculateDaysOverdue(currentDate, dueDate);
                        message += "已逾期 " + daysOverdue + " 天\n" +
                                "需缴纳滞纳金: " + (daysOverdue * 0.5) + " 元";
                    } else {
                        message += "未逾期";
                    }

                    ((JTextArea)((JScrollPane)returnPanel.getComponent(1)).getViewport().getView())
                            .setText(message);
                } else {
                    ((JTextArea)((JScrollPane)returnPanel.getComponent(1)).getViewport().getView())
                            .setText("未找到该读者的借阅记录或该书已归还");
                }
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(mainFrame, "读者ID必须是数字");
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(mainFrame, "查询失败: " + e.getMessage());
        }
    }
    private void returnBook(String isbn) {
        if (isbn.isEmpty()) {
            JOptionPane.showMessageDialog(mainFrame, "请输入ISBN");
            return;
        }

        try {
            // 检查是否有未归还的记录
            String checkSql = "SELECT 1 FROM Record WHERE ISBN = ? AND ReturnDate IS NULL";
            try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                checkStmt.setString(1, isbn);
                ResultSet rs = checkStmt.executeQuery();

                if (!rs.next()) {
                    JOptionPane.showMessageDialog(mainFrame, "该读者没有借阅此书的记录或已归还");
                    return;
                }
            }

            // 执行还书操作
            String readerId = getReaderId(isbn);
            String currentDate = new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
            String updateSql = "UPDATE Record SET ReturnDate = ? WHERE ISBN = ? AND ReturnDate IS NULL";

            try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                updateStmt.setString(1, currentDate);
                updateStmt.setString(2, isbn);

                int rowsAffected = updateStmt.executeUpdate();
                if (rowsAffected > 0) {
                    JOptionPane.showMessageDialog(mainFrame, "还书成功");
                    ((JTextArea)((JScrollPane)returnPanel.getComponent(1)).getViewport().getView())
                            .setText("还书成功\n\nISBN: " + isbn + "\n读者ID: " + readerId + "\n归还日期: " + currentDate);
                } else {
                    JOptionPane.showMessageDialog(mainFrame, "还书失败");
                }
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(mainFrame, "读者ID必须是数字");
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(mainFrame, "还书失败: " + e.getMessage());
        }
    }
    private long calculateDaysOverdue(String currentDate, String dueDate) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
            java.util.Date current = sdf.parse(currentDate);
            java.util.Date due = sdf.parse(dueDate);
            return (current.getTime() - due.getTime()) / (1000 * 60 * 60 * 24);
        } catch (Exception e) {
            return 0;
        }
    }
    private String calculateDueDate(String borrowDate) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
            Date date = sdf.parse(borrowDate);
            Calendar cal = Calendar.getInstance();
            cal.setTime(date);
            cal.add(Calendar.DAY_OF_MONTH, 30); // 借期30天
            return sdf.format(cal.getTime());
        } catch (Exception e) {
            e.printStackTrace();
            return "未知";
        }
    }
    private String getReaderId(String isbn) throws SQLException{
        String sql = "SELECT ReaderID FROM Record WHERE ISBN = ?";
        try(PreparedStatement stmt = conn.prepareStatement(sql)){
            stmt.setString(1, isbn);
            ResultSet rs = stmt.executeQuery();
            return rs.next() ? rs.getString("ReaderID") : "未知";
        }
    }

    // 图书管理面板
    private void createBookManagePanel() {
        bookManagePanel = new JPanel(new BorderLayout(10, 10));
        bookManagePanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // 按钮面板
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addButton = new JButton("添加图书");
        addButton.addActionListener(e -> showAddBookDialog());
        buttonPanel.add(addButton);

        JButton editButton = new JButton("编辑图书");
        editButton.addActionListener(e -> editSelectedBook());
        buttonPanel.add(editButton);

        JButton deleteButton = new JButton("删除图书");
        deleteButton.addActionListener(e -> deleteSelectedBook());
        buttonPanel.add(deleteButton);

        JButton refreshButton = new JButton("刷新");
        refreshButton.addActionListener(e -> refreshBookTable());
        buttonPanel.add(refreshButton);

        bookManagePanel.add(buttonPanel, BorderLayout.NORTH);

        // 图书表格
        bookManageModel = new DefaultTableModel(new Object[]{"ISBN", "书名", "作者", "出版社", "版次", "出版日期", "类型"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        bookManageTable = new JTable(bookManageModel);
        bookManageTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        bookManagePanel.add(new JScrollPane(bookManageTable), BorderLayout.CENTER);

        tabbedPane.addTab("图书管理", bookManagePanel);
        refreshBookTable();
    }
    private void showAddBookDialog() {
        JDialog dialog = new JDialog(mainFrame, "添加图书", true);
        dialog.setSize(400, 400);
        dialog.setLocationRelativeTo(null);
        dialog.setLayout(new GridLayout(8, 2, 5, 5));

        JTextField isbnField = new JTextField();
        JTextField titleField = new JTextField();
        JTextField authorsField = new JTextField();
        JTextField publisherField = new JTextField();
        JTextField editionField = new JTextField();
        JTextField pubDateField = new JTextField();
        JTextField typeField = new JTextField();

        dialog.add(new JLabel("ISBN:"));
        dialog.add(isbnField);
        dialog.add(new JLabel("书名:"));
        dialog.add(titleField);
        dialog.add(new JLabel("作者:"));
        dialog.add(authorsField);
        dialog.add(new JLabel("出版社:"));
        dialog.add(publisherField);
        dialog.add(new JLabel("版次:"));
        dialog.add(editionField);
        dialog.add(new JLabel("出版日期(YYYY-MM-DD):"));
        dialog.add(pubDateField);
        dialog.add(new JLabel("类型:"));
        dialog.add(typeField);

        JButton saveButton = new JButton("保存");
        saveButton.addActionListener(e -> {
            try {
                String isbn = isbnField.getText().trim();
                String title = titleField.getText().trim();
                String authors = authorsField.getText().trim();
                String publisher = publisherField.getText().trim();
                int edition = Integer.parseInt(editionField.getText().trim());
                String pubDate = pubDateField.getText().trim();
                String type = typeField.getText().trim();

                if (isbn.isEmpty() || title.isEmpty() || authors.isEmpty() || publisher.isEmpty() || pubDate.isEmpty()) {
                    JOptionPane.showMessageDialog(dialog, "请填写所有必填字段");
                    return;
                }

                String sql = "INSERT INTO Books (ISBN, Title, Authors, Publisher, EditionNumber, PublicationDate, Type) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, isbn);
                    stmt.setString(2, title);
                    stmt.setString(3, authors);
                    stmt.setString(4, publisher);
                    stmt.setInt(5, edition);
                    stmt.setString(6, pubDate);
                    stmt.setString(7, type);
                    stmt.executeUpdate();

                    JOptionPane.showMessageDialog(dialog, "图书添加成功");
                    dialog.dispose();
                    refreshBookTable();
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "版次必须是数字");
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(dialog, "添加失败: " + ex.getMessage());
            }
        });

        JButton cancelButton = new JButton("取消");
        cancelButton.addActionListener(e -> dialog.dispose());

        dialog.add(saveButton);
        dialog.add(cancelButton);
        dialog.setVisible(true);
    }
    private void editSelectedBook() {
        int selectedRow = bookManageTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(mainFrame, "请选择要编辑的图书");
            return;
        }

        String isbn = (String) bookManageModel.getValueAt(selectedRow, 0);
        JDialog dialog = new JDialog(mainFrame, "编辑图书", true);
        dialog.setSize(400, 400);
        dialog.setLocationRelativeTo(null);
        dialog.setLayout(new GridLayout(8, 2, 5, 5));

        try {
            String sql = "SELECT * FROM Books WHERE ISBN = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, isbn);
                ResultSet rs = stmt.executeQuery();
                if (rs.next()) {
                    JTextField isbnField = new JTextField(rs.getString("ISBN"));
                    isbnField.setEditable(false);
                    JTextField titleField = new JTextField(rs.getString("Title"));
                    JTextField authorsField = new JTextField(rs.getString("Authors"));
                    JTextField publisherField = new JTextField(rs.getString("Publisher"));
                    JTextField editionField = new JTextField(String.valueOf(rs.getInt("EditionNumber")));
                    JTextField pubDateField = new JTextField(rs.getDate("PublicationDate").toString());
                    JTextField typeField = new JTextField(rs.getString("Type"));

                    dialog.add(new JLabel("ISBN:"));
                    dialog.add(isbnField);
                    dialog.add(new JLabel("书名:"));
                    dialog.add(titleField);
                    dialog.add(new JLabel("作者:"));
                    dialog.add(authorsField);
                    dialog.add(new JLabel("出版社:"));
                    dialog.add(publisherField);
                    dialog.add(new JLabel("版次:"));
                    dialog.add(editionField);
                    dialog.add(new JLabel("出版日期(YYYY-MM-DD):"));
                    dialog.add(pubDateField);
                    dialog.add(new JLabel("类型:"));
                    dialog.add(typeField);

                    JButton saveButton = new JButton("保存");
                    saveButton.addActionListener(e -> {
                        try {
                            String title = titleField.getText().trim();
                            String authors = authorsField.getText().trim();
                            String publisher = publisherField.getText().trim();
                            int edition = Integer.parseInt(editionField.getText().trim());
                            String pubDate = pubDateField.getText().trim();
                            String type = typeField.getText().trim();

                            if (title.isEmpty() || authors.isEmpty() || publisher.isEmpty() || pubDate.isEmpty()) {
                                JOptionPane.showMessageDialog(dialog, "请填写所有必填字段");
                                return;
                            }

                            String updateSql = "UPDATE Books SET Title = ?, Authors = ?, Publisher = ?, " +
                                    "EditionNumber = ?, PublicationDate = ?, Type = ? WHERE ISBN = ?";
                            try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                                updateStmt.setString(1, title);
                                updateStmt.setString(2, authors);
                                updateStmt.setString(3, publisher);
                                updateStmt.setInt(4, edition);
                                updateStmt.setString(5, pubDate);
                                updateStmt.setString(6, type);
                                updateStmt.setString(7, isbn);
                                updateStmt.executeUpdate();

                                JOptionPane.showMessageDialog(dialog, "图书信息更新成功");
                                dialog.dispose();
                                refreshBookTable();
                            }
                        } catch (NumberFormatException ex) {
                            JOptionPane.showMessageDialog(dialog, "版次必须是数字");
                        } catch (SQLException ex) {
                            JOptionPane.showMessageDialog(dialog, "更新失败: " + ex.getMessage());
                        }
                    });

                    JButton cancelButton = new JButton("取消");
                    cancelButton.addActionListener(e -> dialog.dispose());

                    dialog.add(saveButton);
                    dialog.add(cancelButton);
                    dialog.setVisible(true);
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(mainFrame, "获取图书信息失败: " + ex.getMessage());
        }
    }
    private void deleteSelectedBook() {
        int selectedRow = bookManageTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(mainFrame, "请选择要删除的图书");
            return;
        }

        String isbn = (String) bookManageModel.getValueAt(selectedRow, 0);
        String title = (String) bookManageModel.getValueAt(selectedRow, 1);

        int confirm = JOptionPane.showConfirmDialog(mainFrame,
                "确定要删除图书《" + title + "》(ISBN: " + isbn + ")吗？",
                "确认删除", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                // 先检查是否有借阅记录
                String checkSql = "SELECT 1 FROM Record WHERE ISBN = ? AND ReturnDate IS NULL";
                try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                    checkStmt.setString(1, isbn);
                    ResultSet rs = checkStmt.executeQuery();
                    if (rs.next()) {
                        JOptionPane.showMessageDialog(mainFrame, "该书有未归还的记录，不能删除");
                        return;
                    }
                }

                String deleteSql = "DELETE FROM Books WHERE ISBN = ?";
                try (PreparedStatement deleteStmt = conn.prepareStatement(deleteSql)) {
                    deleteStmt.setString(1, isbn);
                    int rowsAffected = deleteStmt.executeUpdate();
                    if (rowsAffected > 0) {
                        JOptionPane.showMessageDialog(mainFrame, "图书删除成功");
                        refreshBookTable();
                    }
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(mainFrame, "删除失败: " + ex.getMessage());
            }
        }
    }
    private void refreshBookTable() {
        try {
            bookManageModel.setRowCount(0);
            String sql = "SELECT * FROM Books";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                ResultSet rs = stmt.executeQuery();
                while (rs.next()) {
                    Vector<Object> row = new Vector<>();
                    row.add(rs.getString("ISBN"));
                    row.add(rs.getString("Title"));
                    row.add(rs.getString("Authors"));
                    row.add(rs.getString("Publisher"));
                    row.add(rs.getInt("EditionNumber"));
                    row.add(rs.getDate("PublicationDate"));
                    row.add(rs.getString("Type"));
                    bookManageModel.addRow(row);
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(mainFrame, "刷新图书列表失败: " + ex.getMessage());
        }
    }

    // 读者管理面板
    private void createReaderManagePanel() {
        readerManagePanel = new JPanel(new BorderLayout(10, 10));
        readerManagePanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // 按钮面板
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addButton = new JButton("添加读者");
        addButton.addActionListener(e -> showAddReaderDialog());
        buttonPanel.add(addButton);

        JButton editButton = new JButton("编辑读者");
        editButton.addActionListener(e -> editSelectedReader());
        buttonPanel.add(editButton);

        JButton deleteButton = new JButton("删除读者");
        deleteButton.addActionListener(e -> deleteSelectedReader());
        buttonPanel.add(deleteButton);

        JButton refreshButton = new JButton("刷新");
        refreshButton.addActionListener(e -> refreshReaderTable());
        buttonPanel.add(refreshButton);

        readerManagePanel.add(buttonPanel, BorderLayout.NORTH);

        // 读者表格
        readerManageModel = new DefaultTableModel(new Object[]{"读者ID", "姓", "名", "地址", "电话", "借阅上限"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        readerManageTable = new JTable(readerManageModel);
        readerManageTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        readerManagePanel.add(new JScrollPane(readerManageTable), BorderLayout.CENTER);

        tabbedPane.addTab("读者管理", readerManagePanel);
        refreshReaderTable();
    }
    private void showAddReaderDialog() {
        JDialog dialog = new JDialog(mainFrame, "添加读者", true);
        dialog.setSize(400, 300);
        dialog.setLocationRelativeTo(null);
        dialog.setLayout(new GridLayout(7, 2, 5, 5));

        JTextField readerIdField = new JTextField();
        readerIdField.setEditable(false);
        JTextField firstNameField = new JTextField();
        JTextField lastNameField = new JTextField();
        JTextField addressField = new JTextField();
        JTextField phoneField = new JTextField();
        JTextField limitField = new JTextField("5");
        String nextReaderId;

        try{
            nextReaderId = String.valueOf(getNextReaderId());
        }
        catch (SQLException e){
            e.printStackTrace();
            return;
        }

        dialog.add(new JLabel("读者ID:"));
        readerIdField.setText(nextReaderId);
        dialog.add(readerIdField);
        dialog.add(new JLabel("名:"));
        dialog.add(firstNameField);
        dialog.add(new JLabel("姓:"));
        dialog.add(lastNameField);
        dialog.add(new JLabel("地址:"));
        dialog.add(addressField);
        dialog.add(new JLabel("电话:"));
        dialog.add(phoneField);
        dialog.add(new JLabel("借阅上限:"));
        dialog.add(limitField);

        JButton saveButton = new JButton("保存");
        saveButton.addActionListener(e -> {
            try {
                int readerId = Integer.parseInt(readerIdField.getText().trim());
                String firstName = firstNameField.getText().trim();
                String lastName = lastNameField.getText().trim();
                String address = addressField.getText().trim();
                String phone = phoneField.getText().trim();
                int limit = Integer.parseInt(limitField.getText().trim());

                if (firstName.isEmpty() || lastName.isEmpty()) {
                    JOptionPane.showMessageDialog(dialog, "请填写姓名");
                    return;
                }

                String sql = "INSERT INTO Reader (ReaderID, FirstName, LastName, Address, PhoneNumber, Limits) " +
                        "VALUES (?, ?, ?, ?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setInt(1, readerId);
                    stmt.setString(2, firstName);
                    stmt.setString(3, lastName);
                    stmt.setString(4, address);
                    stmt.setString(5, phone);
                    stmt.setInt(6, limit);
                    stmt.executeUpdate();

                    JOptionPane.showMessageDialog(dialog, "读者添加成功");
                    dialog.dispose();
                    refreshReaderTable();
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "读者ID和借阅上限必须是数字");
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(dialog, "添加失败: " + ex.getMessage());
            }
        });

        JButton cancelButton = new JButton("取消");
        cancelButton.addActionListener(e -> dialog.dispose());

        dialog.add(saveButton);
        dialog.add(cancelButton);
        dialog.setVisible(true);
    }
    private int getNextReaderId() throws SQLException {
        String sql = "SELECT MAX(ReaderID) AS maxId FROM Reader";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("maxId") + 1;
            }
            return 1001;  // 如果表中没有记录，从1开始
        }
    }
    private void editSelectedReader() {
        int selectedRow = readerManageTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(mainFrame, "请选择要编辑的读者");
            return;
        }

        int readerId = (Integer) readerManageModel.getValueAt(selectedRow, 0);
        JDialog dialog = new JDialog(mainFrame, "编辑读者", true);
        dialog.setLocationRelativeTo(null);
        dialog.setSize(400, 300);
        dialog.setLayout(new GridLayout(7, 2, 5, 5));

        try {
            String sql = "SELECT * FROM Reader WHERE ReaderID = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, readerId);
                ResultSet rs = stmt.executeQuery();
                if (rs.next()) {
                    JTextField readerIdField = new JTextField(String.valueOf(rs.getInt("ReaderID")));
                    readerIdField.setEditable(false);
                    JTextField firstNameField = new JTextField(rs.getString("FirstName"));
                    JTextField lastNameField = new JTextField(rs.getString("LastName"));
                    JTextField addressField = new JTextField(rs.getString("Address"));
                    JTextField phoneField = new JTextField(rs.getString("PhoneNumber"));
                    JTextField limitField = new JTextField(String.valueOf(rs.getInt("Limits")));

                    dialog.add(new JLabel("读者ID:"));
                    dialog.add(readerIdField);
                    dialog.add(new JLabel("名:"));
                    dialog.add(firstNameField);
                    dialog.add(new JLabel("姓:"));
                    dialog.add(lastNameField);
                    dialog.add(new JLabel("地址:"));
                    dialog.add(addressField);
                    dialog.add(new JLabel("电话:"));
                    dialog.add(phoneField);
                    dialog.add(new JLabel("借阅上限:"));
                    dialog.add(limitField);

                    JButton saveButton = new JButton("保存");
                    saveButton.addActionListener(e -> {
                        try {
                            String firstName = firstNameField.getText().trim();
                            String lastName = lastNameField.getText().trim();
                            String address = addressField.getText().trim();
                            String phone = phoneField.getText().trim();
                            int limit = Integer.parseInt(limitField.getText().trim());

                            if (firstName.isEmpty() || lastName.isEmpty()) {
                                JOptionPane.showMessageDialog(dialog, "请填写姓名");
                                return;
                            }

                            String updateSql = "UPDATE Reader SET FirstName = ?, LastName = ?, " +
                                    "Address = ?, PhoneNumber = ?, Limits = ? WHERE ReaderID = ?";
                            try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                                updateStmt.setString(1, firstName);
                                updateStmt.setString(2, lastName);
                                updateStmt.setString(3, address);
                                updateStmt.setString(4, phone);
                                updateStmt.setInt(5, limit);
                                updateStmt.setInt(6, readerId);
                                updateStmt.executeUpdate();

                                JOptionPane.showMessageDialog(dialog, "读者信息更新成功");
                                dialog.dispose();
                                refreshReaderTable();
                            }
                        } catch (NumberFormatException ex) {
                            JOptionPane.showMessageDialog(dialog, "借阅上限必须是数字");
                        } catch (SQLException ex) {
                            JOptionPane.showMessageDialog(dialog, "更新失败: " + ex.getMessage());
                        }
                    });

                    JButton cancelButton = new JButton("取消");
                    cancelButton.addActionListener(e -> dialog.dispose());

                    dialog.add(saveButton);
                    dialog.add(cancelButton);
                    dialog.setVisible(true);
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(mainFrame, "获取读者信息失败: " + ex.getMessage());
        }
    }
    private void deleteSelectedReader() {
        int selectedRow = readerManageTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(mainFrame, "请选择要删除的读者");
            return;
        }

        int readerId = (Integer) readerManageModel.getValueAt(selectedRow, 0);
        String firstName = (String) readerManageModel.getValueAt(selectedRow, 1);
        String lastName = (String) readerManageModel.getValueAt(selectedRow, 2);

        int confirm = JOptionPane.showConfirmDialog(mainFrame,
                "确定要删除读者 " + lastName + firstName + "(ID: " + readerId + ")吗？",
                "确认删除", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                // 先检查是否有未归还的图书
                String checkSql = "SELECT 1 FROM Record WHERE ReaderID = ? AND ReturnDate IS NULL";
                try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                    checkStmt.setInt(1, readerId);
                    ResultSet rs = checkStmt.executeQuery();
                    if (rs.next()) {
                        JOptionPane.showMessageDialog(mainFrame, "该读者有未归还的图书，不能删除");
                        return;
                    }
                }

                String deleteSql = "DELETE FROM Reader WHERE ReaderID = ?";
                try (PreparedStatement deleteStmt = conn.prepareStatement(deleteSql)) {
                    deleteStmt.setInt(1, readerId);
                    int rowsAffected = deleteStmt.executeUpdate();
                    if (rowsAffected > 0) {
                        JOptionPane.showMessageDialog(mainFrame, "读者删除成功");
                        refreshReaderTable();
                    }
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(mainFrame, "删除失败: " + ex.getMessage());
            }
        }
    }
    private void refreshReaderTable() {
        try {
            readerManageModel.setRowCount(0);
            String sql = "SELECT * FROM Reader";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                ResultSet rs = stmt.executeQuery();
                while (rs.next()) {
                    Vector<Object> row = new Vector<>();
                    row.add(rs.getInt("ReaderID"));
                    row.add(rs.getString("FirstName"));
                    row.add(rs.getString("LastName"));
                    row.add(rs.getString("Address"));
                    row.add(rs.getString("PhoneNumber"));
                    row.add(rs.getInt("Limits"));
                    readerManageModel.addRow(row);
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(mainFrame, "刷新读者列表失败: " + ex.getMessage());
        }
    }

    //查询借阅记录
    private void createReaderRecordPanel() {
        JPanel readerRecordPanel = new JPanel(new BorderLayout(10, 10));
        readerRecordPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // 输入区域
        JPanel inputPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        inputPanel.add(new JLabel("读者ID:"));
        JTextField readerIdField = new JTextField(10);
        inputPanel.add(readerIdField);

        JButton searchButton = new JButton("查询借阅记录");
        searchButton.addActionListener(e -> searchReaderRecords(readerIdField.getText().trim()));
        inputPanel.add(searchButton);

        readerRecordPanel.add(inputPanel, BorderLayout.NORTH);

        // 结果表格
        DefaultTableModel recordModel = new DefaultTableModel(
                new Object[]{"记录ID", "ISBN", "书名", "借阅日期", "归还日期", "状态"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable recordTable = new JTable(recordModel);
        recordTable.setAutoCreateRowSorter(true);
        JScrollPane scrollPane = new JScrollPane(recordTable);

        // 添加到面板
        readerRecordPanel.add(scrollPane, BorderLayout.CENTER);

        // 添加到选项卡
        tabbedPane.addTab("读者借阅记录", readerRecordPanel);
    }
    private void searchReaderRecords(String readerIdStr) {
        if (readerIdStr.isEmpty()) {
            JOptionPane.showMessageDialog(mainFrame, "请输入读者ID");
            return;
        }

        try {
            int readerId = Integer.parseInt(readerIdStr);

            // 获取读者信息
            String readerInfo = getReaderInfo(readerId);
            if (readerInfo == null) {
                JOptionPane.showMessageDialog(mainFrame, "该读者ID不存在");
                return;
            }

            // 获取借阅记录
            String sql = "SELECT r.RecordID, r.ISBN, b.Title, r.BorrowingDate, r.ReturnDate " +
                    "FROM Record r JOIN Books b ON r.ISBN = b.ISBN " +
                    "WHERE r.ReaderID = ? " +
                    "ORDER BY r.BorrowingDate DESC";

            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, readerId);
                ResultSet rs = stmt.executeQuery();

                // 获取当前选项卡中的表格模型
                JScrollPane scrollPane = (JScrollPane)((JPanel)tabbedPane.getComponentAt(tabbedPane.getSelectedIndex())).getComponent(1);
                JTable recordTable = (JTable)scrollPane.getViewport().getView();
                DefaultTableModel model = (DefaultTableModel)recordTable.getModel();
                model.setRowCount(0);

                // 填充结果
                while (rs.next()) {
                    Vector<Object> row = new Vector<>();
                    row.add(rs.getInt("RecordID"));
                    row.add(rs.getString("ISBN"));
                    row.add(rs.getString("Title"));
                    row.add(rs.getDate("BorrowingDate"));
                    row.add(rs.getDate("ReturnDate"));

                    // 计算状态
                    String status;
                    if (rs.getDate("ReturnDate") == null) {
                        status = "未归还";
                    } else {
                        status = "已归还";
                    }
                    row.add(status);

                    model.addRow(row);
                }

                // 显示读者信息
                JOptionPane.showMessageDialog(mainFrame,
                        "读者信息:\n" + readerInfo +
                                "\n\n共找到 " + model.getRowCount() + " 条借阅记录");
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(mainFrame, "读者ID必须是数字");
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(mainFrame, "查询失败: " + e.getMessage());
        }
    }
    private String getReaderInfo(int readerId) throws SQLException {
        String sql = "SELECT FirstName, LastName, Limits FROM Reader WHERE ReaderID = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, readerId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return "ID: " + readerId + "\n" +
                        "姓名: " + rs.getString("LastName") + rs.getString("FirstName") + "\n" +
                        "借阅上限: " + rs.getInt("Limits");
            }
            return null;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            new LibrarySystem2();
        });
    }


}



