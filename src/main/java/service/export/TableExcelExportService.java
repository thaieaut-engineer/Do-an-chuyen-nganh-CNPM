package service.export;

import java.awt.Component;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JFileChooser;
import javax.swing.JTable;
import model.report.ReportDocument;
import view.component.UIStyle;

public final class TableExcelExportService {
    private TableExcelExportService() { }
    public static void export(Component parent,String title,String filename,JTable table){
        JFileChooser chooser=new JFileChooser();chooser.setSelectedFile(new File(filename+".xlsx"));
        if(chooser.showSaveDialog(parent)!=JFileChooser.APPROVE_OPTION)return;
        Path target=chooser.getSelectedFile().toPath();if(!target.toString().toLowerCase().endsWith(".xlsx"))target=target.resolveSibling(target.getFileName()+".xlsx");
        try{List<String> headers=new ArrayList<>();for(int c=0;c<table.getColumnCount();c++)headers.add(table.getColumnName(c));List<List<Object>> rows=new ArrayList<>();for(int r=0;r<table.getRowCount();r++){List<Object> row=new ArrayList<>();for(int c=0;c<table.getColumnCount();c++)row.add(table.getValueAt(r,c));rows.add(row);}new ExcelExportService().export(new ReportDocument(title,filename,"",LocalDateTime.now(),headers,rows),target);UIStyle.showSuccess(parent,"Đã xuất Excel: "+target.getFileName());}catch(Exception e){UIStyle.showError(parent,"Không thể xuất Excel: "+e.getMessage());}
    }
}
