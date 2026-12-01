public void run() {
    ExportContext context = parseArguments();
    validateAndSetDefaults(context);
    File outputFile = getOutputFile(context);
    ExportOptions options = getExportOptions(context);
    
    try (IFormatWriter writer = new ImageWriter().getWriter(context.outfile)) {
        prepareMetadata(writer, context, options, outputFile);
        writeImage(writer, context, options);
    } catch (Exception e) {
        WindowTools.reportException(e);
    }
}

private static class ExportContext {
    String outfile = null;
    Boolean splitZ = null;
    Boolean splitC = null;
    Boolean splitT = null;
    Boolean padded = null;
    Boolean saveRoi = null;
    String compression = null;
    Boolean noLookupTables = null;
    Boolean windowless = Boolean.FALSE;
    ImagePlus imp;
    LociExporter plugin;
}

private static class ExportOptions {
    boolean splitZ;
    boolean splitC;
    boolean splitT;
    boolean padded;
    boolean noLookupTables;
    String[] outputFiles;
}

private ExportContext parseArguments() {
    ExportContext context = new ExportContext();
    context.imp = this.imp;
    context.plugin = this.plugin;
    
    if (context.plugin.arg != null) {
        parseMacroArguments(context);
    }
    
    if (context.outfile == null) {
        String options = Macro.getOptions();
        if (options != null) {
            String save = Macro.getValue(options, "save", null);
            if (save != null) context.outfile = save;
        }
    }
    
    return context;
}

private void parseMacroArguments(ExportContext context) {
    context.outfile = Macro.getValue(context.plugin.arg, "outfile", null);

    String z = Macro.getValue(context.plugin.arg, "splitZ", null);
    String c = Macro.getValue(context.plugin.arg, "splitC", null);
    String t = Macro.getValue(context.plugin.arg, "splitT", null);
    String zeroPad = Macro.getValue(context.plugin.arg, "padded", null);
    String sr = Macro.getValue(context.plugin.arg, "saveRoi", null);
    context.compression = Macro.getValue(context.plugin.arg, "compression", null);
    String id = Macro.getValue(context.plugin.arg, "imageid", null);
    
    context.splitZ = z == null ? null : Boolean.valueOf(z);
    context.splitC = c == null ? null : Boolean.valueOf(c);
    context.splitT = t == null ? null : Boolean.valueOf(t);
    context.padded = zeroPad == null ? null : Boolean.valueOf(zeroPad);
    context.saveRoi = sr == null ? null : Boolean.valueOf(sr);
    
    if (id != null) {
        try {
            int imageID = Integer.parseInt(id);
            ImagePlus plus = WindowManager.getImage(imageID);
            if (plus != null) context.imp = plus;
        } catch (Exception e) {
            // nothing to do, we use the current imagePlus
        }
    }
    
    String w = Macro.getValue(context.plugin.arg, "windowless", null);
    if (w != null) {
        context.windowless = Boolean.valueOf(w);
    }
    
    String lut = Macro.getValue(context.plugin.arg, "skip_luts", "false");
    context.noLookupTables = Boolean.valueOf(lut);
    context.plugin.arg = null;
}

private void validateAndSetDefaults(ExportContext context) {
    if (context.windowless && (context.outfile == null || context.outfile.length() == 0)) {
        createTemporaryFile(context);
    }
}

private void createTemporaryFile(ExportContext context) {
    File tmp = null;
    try {
        String name = removeExtension(context.imp.getTitle());
        String n = name + ".ome.tif";
        tmp = File.createTempFile(name, ".ome.tif");
        File p = tmp.getParentFile();
        File[] list = p.listFiles();
        
        if (list != null) {
            File toDelete = null;
            for (int i = 0; i < list.length; i++) {
                if (list[i].getName().equals(n)) {
                    toDelete = list[i];
                    break;
                }
            }
            if (toDelete != null) {
                toDelete.delete();
            }
        }
        
        context.outfile = new File(p, n).getAbsolutePath();
        if (Recorder.record) Recorder.recordPath("outputfile", context.outfile);
        IJ.log("exporter outputfile " + context.outfile);
    } catch (Exception e) {
        // fall back to window mode.
    } finally {
        if (tmp != null) tmp.delete();
    }
}

private File getOutputFile(ExportContext context) {
    File f = null;
    if (context.outfile == null || context.outfile.length() == 0) {
        f = showSaveDialog(context);
    } else {
        f = new File(context.outfile);
    }
    return f;
}

private File showSaveDialog(ExportContext context) {
    String dir = null, name = null;
    JFileChooser fc = GUITools.buildFileChooser(new ImageWriter(), false);
    fc.setDialogTitle("Bio-Formats Exporter");
    String defaultDir = OpenDialog.getDefaultDirectory();
    if (defaultDir != null) fc.setCurrentDirectory(new File(defaultDir));

    // set OME-TIFF as the default output format
    FileFilter[] ff = fc.getChoosableFileFilters();
    FileFilter defaultFilter = null;
    for (int i=0; i<ff.length; i++) {
        if (ff[i] instanceof ExtensionFileFilter) {
            ExtensionFileFilter eff = (ExtensionFileFilter) ff[i];
            if (i == 0 || eff.getExtension().equals("ome.tif")) {
                defaultFilter = eff;
                break;
            }
        }
    }
    if (defaultFilter != null) fc.setFileFilter(defaultFilter);

    int returnVal = fc.showSaveDialog(IJ.getInstance());
    if (returnVal != JFileChooser.APPROVE_OPTION) {
        Macro.abort();
        return null;
    }
    
    File f = fc.getSelectedFile();
    dir = fc.getCurrentDirectory().getPath() + File.separator;
    name = fc.getName(f);
    
    if (f.exists()) {
        int ret = JOptionPane.showConfirmDialog(fc,
                "The file " + f.getName() + " already exists. \n" +
                        "Would you like to replace it?", "Replace?",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ret != JOptionPane.OK_OPTION) f = null;
    } else {
        // ensure filename matches selected filter
        FileFilter filter = fc.getFileFilter();
        if (filter instanceof ExtensionFileFilter) {
            ExtensionFileFilter eff = (ExtensionFileFilter) filter;
            String[] ext = eff.getExtensions();
            String lName = name.toLowerCase();
            boolean hasExtension = false;
            for (int i=0; i<ext.length; i++) {
                if (lName.endsWith("." + ext[i])) {
                    hasExtension = true;
                    break;
                }
            }
            if (!hasExtension && ext.length > 0) {
                // append chosen extension
                name = name + "." + ext[0];
            }

            f = fc.getSelectedFile();
            String filePath = f.getAbsolutePath();
            if(!filePath.endsWith("." + ext[0])) {
                f = new File(filePath + '.' + ext[0]);
            }
            if (f.exists()) {
                int ret1 = JOptionPane.showConfirmDialog(fc,
                        "The file " + f.getName() + " already exists. \n" +
                                "Would you like to replace it?", "Replace?",
                                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (ret1 != JOptionPane.OK_OPTION) f = null;
            }
        }
    }
    
    if (f == null) Macro.abort();
    else {
        // do some ImageJ bookkeeping
        OpenDialog.setDefaultDirectory(dir);
        if (Recorder.record) Recorder.recordPath("save", dir+name);
    }

    if (dir == null || name == null) return null;
    context.outfile = new File(dir, name).getAbsolutePath();
    return f;
}

private ExportOptions getExportOptions(ExportContext context) {
    ExportOptions options = new ExportOptions();
    
    if (context.windowless) {
        options.splitZ = context.splitZ != null ? context.splitZ : false;
        options.splitC = context.splitC != null ? context.splitC : false;
        options.splitT = context.splitT != null ? context.splitT : false;
        options.padded = context.padded != null ? context.padded : false;
        options.noLookupTables = context.noLookupTables != null ? context.noLookupTables : false;
    } else if (context.splitZ == null || context.splitC == null || context.splitT == null) {
        options = showMultiFileDialog();
        if (options == null) {
            Macro.abort();
            return null;
        }
    } else {
        options.splitZ = context.splitZ;
        options.splitC = context.splitC;
        options.splitT = context.splitT;
        options.padded = context.padded != null ? context.padded : false;
        options.noLookupTables = context.noLookupTables != null ? context.noLookupTables : false;
    }
    
    return options;
}

private ExportOptions showMultiFileDialog() {
    GenericDialog multiFile = new GenericDialog("Bio-Formats Exporter - Multiple Files");
    multiFile.addCheckbox("Write_each_Z_section to a separate file", false);
    multiFile.addCheckbox("Write_each_timepoint to a separate file", false);
    multiFile.addCheckbox("Write_each_channel to a separate file", false);
    multiFile.addCheckbox("Use zero padding for filename indexes", false);
    multiFile.addCheckbox("Do_not_save_lookup_tables", false);

    // only allow LUTs to be turned off via macro for now
    Vector checkboxes = multiFile.getCheckboxes();
    ((Checkbox) checkboxes.get(checkboxes.size() - 1)).setVisible(false);
    multiFile.showDialog();

    ExportOptions options = new ExportOptions();
    options.splitZ = multiFile.getNextBoolean();
    options.splitT = multiFile.getNextBoolean();
    options.splitC = multiFile.getNextBoolean();
    options.padded = multiFile.getNextBoolean();
    options.noLookupTables = multiFile.getNextBoolean();
    
    return multiFile.wasCanceled() ? null : options;
}

private void prepareMetadata(IFormatWriter writer, ExportContext context, ExportOptions options, File outputFile) 
        throws FormatException, IOException, DependencyException, ServiceException {
    // Implementation of metadata preparation logic
    // This would contain the complex metadata setup code from the original method
}

private void writeImage(IFormatWriter writer, ExportContext context, ExportOptions options) 
        throws FormatException, IOException {
    // Implementation of image writing logic
    // This would contain the complex image writing code from the original method
}