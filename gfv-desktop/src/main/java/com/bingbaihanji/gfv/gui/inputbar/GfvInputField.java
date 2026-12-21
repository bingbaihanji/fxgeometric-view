package com.bingbaihanji.gfv.gui.inputbar;

import java.util.ArrayList;
import java.util.List;

import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.util.LowerCaseDictionary;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.common.gui.util.TableSymbols;
import com.bingbaihanji.gfv.GfvApp;

import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.stage.Popup;

/**
 * 输入栏文本框: 命令补全弹窗, 输入历史上下键切换 (对照 GeoGebra desktop 的 AutoCompleteTextFieldD 简化实现).
 */
public class GfvInputField extends TextField {

    private static final int MAX_SUGGESTIONS = 10;

    private final GfvApp app;
    private final List<String> commandNames = new ArrayList<>();
    private final List<String> history = new ArrayList<>();
    private final Popup popup = new Popup();
    private final ListView<String> suggestionList = new ListView<>();
    private int historyIndex;
    private boolean suppressSuggestions;
    private String lastHistoryText;

    public GfvInputField(GfvApp app) {
        this.app = app;
        getStyleClass().add("gfv-input-field");
        setPromptText("");
        commandNames.addAll(loadCommandNames());
        suggestionList.setPrefWidth(230);
        suggestionList.setPrefHeight(180);
        suggestionList.getStyleClass().add("gfv-suggestion-list");
        suggestionList.setFocusTraversable(false);
        popup.getContent().add(suggestionList);
        popup.setAutoHide(true);
        popup.setAutoFix(true);

        textProperty().addListener((obs, oldV, newV) -> {
            if (suppressSuggestions) {
                return;
            }
            historyIndex = history.size();
            updateSuggestions(newV);
        });
        setOnKeyPressed(this::handleKeyPressed);
        focusedProperty().addListener((obs, oldV, newV) -> {
            if (!newV) {
                hideSuggestions();
            }
        });
    }

    private List<String> loadCommandNames() {
        Localization loc = app.getLocalization();
        java.util.TreeSet<String> names = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        try {
            LowerCaseDictionary dict = app.getCommandDictionary();
            if (dict != null) {
                for (String s : dict.keySet()) {
                    String cmd = dict.get(s);
                    if (cmd != null && !cmd.isEmpty()) {
                        names.add(cmd);
                    }
                }
            }
            String[] funcs = TableSymbols.getTranslatedFunctions(app);
            if (funcs != null) {
                for (String f : funcs) {
                    if (f == null) {
                        continue;
                    }
                    int idx = f.indexOf(' ');
                    String name = idx >= 0 ? f.substring(idx + 1) : f;
                    if (!name.isEmpty()) {
                        names.add(name);
                    }
                }
            }
        } catch (RuntimeException e) {
            // 字典未初始化时忽略并记录调试日志
            Log.debug(e);
        }
        return new ArrayList<>(names);
    }

    /**
     * 重新加载命令字典 (文件加载宏后命令可能变化).
     */
    public void reloadCommands() {
        commandNames.clear();
        commandNames.addAll(loadCommandNames());
    }

    private void updateSuggestions(String text) {
        if (text == null || text.isEmpty()) {
            hideSuggestions();
            return;
        }
        int caret = getCaretPosition();
        if (caret > text.length()) {
            caret = text.length();
        }
        int start = caret;
        while (start > 0) {
            char c = text.charAt(start - 1);
            if (Character.isLetterOrDigit(c) || c == '_') {
                start--;
            } else {
                break;
            }
        }
        if (start == caret) {
            hideSuggestions();
            return;
        }
        String prefix = text.substring(start, caret);
        String lower = prefix.toLowerCase();
        List<String> matches = new ArrayList<>();
        for (String name : commandNames) {
            if (name.toLowerCase().startsWith(lower)) {
                matches.add(name);
                if (matches.size() >= MAX_SUGGESTIONS) {
                    break;
                }
            }
        }
        if (matches.isEmpty() || (matches.size() == 1 && matches.get(0).equalsIgnoreCase(prefix))) {
            hideSuggestions();
            return;
        }
        suggestionList.getItems().setAll(matches);
        suggestionList.getSelectionModel().select(0);
        Point2D anchor = localToScreen(0, getHeight());
        if (anchor != null) {
            popup.show(this, anchor.getX(), anchor.getY());
        }
    }

    public void hideSuggestions() {
        if (popup.isShowing()) {
            popup.hide();
        }
    }

    public boolean isSuggestionsShowing() {
        return popup.isShowing();
    }

    private void acceptSuggestion() {
        String suggestion = suggestionList.getSelectionModel().getSelectedItem();
        if (suggestion == null) {
            hideSuggestions();
            return;
        }
        String text = getText() == null ? "" : getText();
        int caret = getCaretPosition();
        int start = caret;
        while (start > 0) {
            char c = text.charAt(start - 1);
            if (Character.isLetterOrDigit(c) || c == '_') {
                start--;
            } else {
                break;
            }
        }
        String before = text.substring(0, start);
        String after = text.substring(caret);
        boolean isCommand = isCommandName(suggestion);
        String inserted = suggestion;
        int newCaret;
        if (isCommand && !after.startsWith("[")) {
            inserted = suggestion + "[]";
            newCaret = before.length() + suggestion.length() + 1;
        } else {
            newCaret = before.length() + suggestion.length();
        }
        suppressSuggestions = true;
        try {
            setText(before + inserted + after);
            positionCaret(newCaret);
        } finally {
            suppressSuggestions = false;
        }
        hideSuggestions();
    }

    private boolean isCommandName(String name) {
        try {
            return app.getLocalization().getReverseCommand(name) != null;
        } catch (RuntimeException e) {
            return true;
        }
    }

    private void handleKeyPressed(javafx.scene.input.KeyEvent e) {
        if (popup.isShowing()) {
            if (e.getCode() == KeyCode.DOWN) {
                int idx = suggestionList.getSelectionModel().getSelectedIndex();
                if (idx + 1 < suggestionList.getItems().size()) {
                    suggestionList.getSelectionModel().select(idx + 1);
                }
                e.consume();
                return;
            }
            if (e.getCode() == KeyCode.UP) {
                int idx = suggestionList.getSelectionModel().getSelectedIndex();
                if (idx > 0) {
                    suggestionList.getSelectionModel().select(idx - 1);
                }
                e.consume();
                return;
            }
            if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.TAB) {
                acceptSuggestion();
                e.consume();
                return;
            }
            if (e.getCode() == KeyCode.ESCAPE) {
                hideSuggestions();
                e.consume();
                return;
            }
        }
        if (e.getCode() == KeyCode.UP && !popup.isShowing()) {
            if (historyIndex > 0 && !history.isEmpty()) {
                if (historyIndex == history.size()) {
                    lastHistoryText = getText();
                }
                historyIndex--;
                suppressSuggestions = true;
                try {
                    setText(history.get(historyIndex));
                    positionCaret(getText().length());
                } finally {
                    suppressSuggestions = false;
                }
                hideSuggestions();
            }
            e.consume();
            return;
        }
        if (e.getCode() == KeyCode.DOWN && !popup.isShowing()) {
            if (historyIndex < history.size()) {
                historyIndex++;
                suppressSuggestions = true;
                try {
                    String value = historyIndex == history.size()
                            ? (lastHistoryText == null ? "" : lastHistoryText)
                            : history.get(historyIndex);
                    setText(value);
                    positionCaret(getText().length());
                } finally {
                    suppressSuggestions = false;
                }
                hideSuggestions();
            }
            e.consume();
            return;
        }
        if (e.getCode() == KeyCode.ESCAPE) {
            hideSuggestions();
            return;
        }
        if (e.getCode() == KeyCode.ENTER) {
            // 由外部注册的 onAction 处理
            hideSuggestions();
        }
    }

    /**
     * 添加一条输入历史.
     */
    public void addToHistory(String input) {
        if (input == null || input.trim().isEmpty()) {
            return;
        }
        history.remove(input);
        history.add(input);
        if (history.size() > 100) {
            history.remove(0);
        }
        historyIndex = history.size();
    }

    /**
     * 将文本插入光标处并定位光标.
     */
    public void insertText(String text) {
        if (text == null) {
            return;
        }
        int pos = getCaretPosition();
        String old = getText() == null ? "" : getText();
        suppressSuggestions = true;
        try {
            setText(old.substring(0, pos) + text + old.substring(pos));
            positionCaret(pos + text.length());
        } finally {
            suppressSuggestions = false;
        }
    }

    /**
     * 按当前输入解析命令名 (若有), 用于错误处理/帮助定位.
     */
    public String getCurrentCommandName() {
        String text = getText();
        if (text == null) {
            return null;
        }
        int bracket = text.indexOf('[');
        if (bracket <= 0) {
            return null;
        }
        String cmd = text.substring(0, bracket).trim();
        if (!cmd.isEmpty() && cmd.chars().allMatch(Character::isLetter)) {
            return cmd;
        }
        return null;
    }

    /**
     * 用于校验弹出位置.
     */
    public Point2D screenAnchor() {
        return localToScreen(0, getHeight());
    }
}
