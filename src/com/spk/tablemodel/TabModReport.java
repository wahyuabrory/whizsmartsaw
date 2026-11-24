package com.spk.tablemodel;

import com.spk.model.Report;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;

public class TabModReport extends AbstractTableModel {

    private final List<Report> list = new ArrayList<>();

    public Report getData(int index){
        return list.get(index);
    }

    public void clear(){
        list.clear();
        fireTableDataChanged();
    }

    public void setData(List<Report> list){
        clear();
        this.list.addAll(list);
        fireTableDataChanged();
    }

    private final String[] columnNames = {
        "No",
        "Nama Pelanggan",
        "Lokasi",
        "Pelayanan",
        "Harga",
        "Kebersihan",
        "Fasilitas",
        "Kenyamanan"
    };

    @Override
    public int getRowCount() {
        return list.size();
    }

    @Override
    public int getColumnCount() {
        return columnNames.length;
    }

    private int rowOffset = 0;

    public void setRowOffset(int offset) {
        this.rowOffset = offset;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {

        Report model = list.get(rowIndex);

        switch (columnIndex) {
            case 0:
                return rowOffset + rowIndex + 1;
            case 1:
                return model.getNamaPelanggan();
            case 2:
                return String.format(model.getLokasi());
            case 3:
                return String.format(model.getPelayanan());
            case 4:
                return String.format(model.getHarga());
            case 5:
                return String.format(model.getKebersihan());
            case 6:
                return String.format(model.getFasilitas());
            case 7:
                return String.format(model.getKenyamanan());
            default:
                return null;
        }
    }

    @Override
    public String getColumnName(int column) {
        return columnNames[column];
    }
}