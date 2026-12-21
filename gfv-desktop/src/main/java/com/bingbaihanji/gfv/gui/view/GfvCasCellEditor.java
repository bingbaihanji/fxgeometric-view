package com.bingbaihanji.gfv.gui.view;

import com.bingbaihanji.geo.common.cas.view.CASTableCellEditor;

import javafx.scene.control.TextField;

/**
 * GFV CAS 单元格编辑器:在无界面状态下保存输入文本与选区, 绑定 JavaFX 输入框后与其双向同步.
 */
public final class GfvCasCellEditor implements CASTableCellEditor {

    private final GfvCasTable table;
    private String input = "";
    private int selectionStart;
    private int selectionEnd;
    private TextField field;
    private boolean syncing;
    private double pixelRatio = 1.0;

    GfvCasCellEditor(GfvCasTable table) {
        this.table = table;
    }

    /**
     * 绑定行内编辑输入框.
     *
     * @param textField JavaFX 输入框
     */
    void bindField(TextField textField) {
        field = textField;
        field.textProperty().addListener((obs, oldV, newV) -> {
            if (!syncing) {
                input = newV == null ? "" : newV;
            }
        });
        applySelectionToField();
    }

    /**
     * 解绑行内编辑输入框, 保留当前文本.
     */
    void unbindField() {
        if (field != null) {
            String text = field.getText();
            input = text == null ? "" : text;
        }
        field = null;
    }

    /**
     * 在当前光标或选区位置插入文本, 用于插入行引用.
     *
     * @param text 待插入文本
     */
    void insertText(String text) {
        String value = text == null ? "" : text;
        if (field != null) {
            field.replaceSelection(value);
            String textValue = field.getText();
            input = textValue == null ? "" : textValue;
            return;
        }
        int start = clamp(Math.min(selectionStart, selectionEnd));
        int end = clamp(Math.max(selectionStart, selectionEnd));
        input = input.substring(0, start) + value + input.substring(end);
        selectionStart = start + value.length();
        selectionEnd = selectionStart;
    }

    @Override
    public int getInputSelectionEnd() {
        if (field != null) {
            return clamp(field.getSelection().getEnd());
        }
        return clamp(selectionEnd);
    }

    @Override
    public int getInputSelectionStart() {
        if (field != null) {
            return clamp(field.getSelection().getStart());
        }
        return clamp(selectionStart);
    }

    @Override
    public String getInputSelectedText() {
        if (field != null) {
            String selected = field.getSelectedText();
            return selected == null ? "" : selected;
        }
        int start = clamp(Math.min(selectionStart, selectionEnd));
        int end = clamp(Math.max(selectionStart, selectionEnd));
        return input.substring(start, end);
    }

    @Override
    public String getInput() {
        if (field != null) {
            String text = field.getText();
            return text == null ? "" : text;
        }
        return input;
    }

    @Override
    public void setInputSelectionStart(int selStart) {
        selectionStart = Math.max(0, selStart);
        applySelectionToField();
    }

    @Override
    public void setInputSelectionEnd(int selEnd) {
        selectionEnd = Math.max(0, selEnd);
        applySelectionToField();
    }

    @Override
    public void clearInputText() {
        setInput("");
        selectionStart = 0;
        selectionEnd = 0;
        applySelectionToField();
    }

    @Override
    public void setInput(String string) {
        String value = string == null ? "" : string;
        input = value;
        selectionStart = value.length();
        selectionEnd = value.length();
        if (field != null) {
            if (!value.equals(field.getText())) {
                syncing = true;
                try {
                    field.setText(value);
                } finally {
                    syncing = false;
                }
            }
            applySelectionToField();
        }
    }

    @Override
    public void ensureEditing() {
        if (table.isEditing()) {
            return;
        }
        int row = table.getSelectedRow();
        if (row < 0) {
            row = table.getRowCount() - 1;
        }
        if (row < 0) {
            row = 0;
        }
        table.startEditingRow(row);
    }

    @Override
    public void onEnter(boolean explicit) {
        table.handleEditorEnter(explicit);
    }

    @Override
    public boolean hasFocus() {
        return field != null && field.isFocused();
    }

    @Override
    public void setPixelRatio(double ratio) {
        pixelRatio = ratio;
    }

    @Override
    public void setLabels() {
        // 编辑器仅承载输入文本, 无独立标签需要本地化
    }

    /**
     * 读取像素比例, 供界面缩放使用.
     *
     * @return 像素比例
     */
    public double getPixelRatio() {
        return pixelRatio;
    }

    private void applySelectionToField() {
        if (field == null) {
            return;
        }
        String text = getInput();
        int start = clamp(selectionStart);
        int end = clamp(selectionEnd);
        if (start > end) {
            int temp = start;
            start = end;
            end = temp;
        }
        if (start == end && start == text.length()) {
            field.positionCaret(start);
        } else {
            field.selectRange(start, end);
        }
    }

    private int clamp(int position) {
        int length = getInput().length();
        if (position < 0) {
            return 0;
        }
        if (position > length) {
            return length;
        }
        return position;
    }
}
