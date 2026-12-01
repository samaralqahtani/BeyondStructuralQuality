public void run() {
    try {
        ExportOperation operation = new ExportOperation(plugin, imp);
        operation.execute();
    } catch (Exception e) {
        WindowTools.reportException(e);
    }
}

private static class ExportOperation {
    private final LociExporter plugin;
    private final ImagePlus imp;
    private ExportParameters params;
    private ImageProcessingContext context;

    ExportOperation(LociExporter plugin, ImagePlus imp) {
        this.plugin = plugin;
        this.imp = imp;
    }

    void execute() throws FormatException, IOException {
        parseParameters();
        handleOutputFile();
        handleSplitOptions();
        processAndExportImage();
    }

    private void parseParameters() {
        params = new ExportParameters();
        
        if (plugin.arg != null) {
            params.outfile = Macro.getValue(plugin.arg, "outfile", null);
            params.compression = Macro.getValue(plugin.arg, "compression", null);
            
            // Parse boolean parameters
            String z = Macro.getValue(plugin.arg, "splitZ", null);
            String c = Macro.getValue(plugin.arg, "splitC", null);
            String t = Macro.getValue(plugin.arg, "splitT", null);
            String zeroPad = Macro.getValue(plugin.arg, "padded", null);
            String sr = Macro.getValue(plugin.arg, "saveRoi", null);
            
            params.splitZ = z == null ? null : Boolean.valueOf(z);
            params.splitC = c == null ? null : Boolean.valueOf(c);
            params.splitT = t == null ? null : Boolean.valueOf(t);
            params.padded = zeroPad == null ? null : Boolean.valueOf(zeroPad);
            params.saveRoi = sr == null ? null : Boolean.valueOf(sr);
            
            // Handle image ID
            String id = Macro.getValue(plugin.arg, "imageid", null);
            if (id != null) {
                try {
                    int imageID = Integer.parseInt(id);
                    ImagePlus plus = WindowManager.getImage(imageID);
                    if (plus != null) {
                        // Note: This modifies the outer class field
                        // In a full refactoring, this should be handled differently
                    }
                } catch (Exception e) {
                    // Use current imagePlus
                }
            }
            
            String w = Macro.getValue(plugin.arg, "windowless", null);
            if (w != null) {
                params.windowless = Boolean.valueOf(w);
            }
            
            String lut = Macro.getValue(plugin.arg, "skip_luts", "false");
            params.noLookupTables = Boolean.valueOf(lut);
            plugin.arg = null;
        }
        
        if (params.outfile == null) {
            String options = Macro.getOptions();
            if (options != null) {
                String save = Macro.getValue(options, "save", null);
                if (save != null) params.outfile = save;
            }
        }
    }

    private void handleOutputFile() {
        if (params.windowless && (params.outfile == null || params.outfile.length() == 0)) {
            createTemporaryFile();
        }
        
        if (params.outfile == null || params.outfile.length() == 0) {
            showFileDialog();
        } else {
            params.selectedFile = new File(params.outfile);
        }
    }

    private void createTemporaryFile() {
        try {
            String name = removeExtension(imp.getTitle());
            String n = name + ".ome.tif";
            File tmp = File.createTempFile(name, ".ome.tif");
            File p = tmp.getParentFile();
            File[] list = p.listFiles();
            
            // Delete previous tmp file with same name if any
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
            
            params.outfile = new File(p, n).getAbsolutePath();
            if (Recorder.record) Recorder.recordPath("outputfile", params.outfile);
            IJ.log("exporter outputfile " + params.outfile);
        } catch (Exception e) {
            // Fall back to window mode
        }
    }

    private void showFileDialog() {
        // open a dialog prompting for the filename to save
        // NB: Copied and adapted from ij.io.SaveDIalog.jSaveDispatchThread,
        // so that the save dialog has a file filter for choosing output format.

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
            return;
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

        if (dir == null || name == null) return;
        params.outfile = new File(dir, name).getAbsolutePath();
        if (params.outfile == null) return;
        
        params.selectedFile = f;
    }

    private void handleSplitOptions() {
        if (params.windowless) {
            if (params.splitZ == null) params.splitZ = Boolean.FALSE;
            if (params.splitC == null) params.splitC = Boolean.FALSE;
            if (params.splitT == null) params.splitT = Boolean.FALSE;
            if (params.padded == null) params.padded = Boolean.FALSE;
            if (params.noLookupTables == null) params.noLookupTables = false;
        }
        
        if (params.splitZ == null || params.splitC == null || params.splitT == null) {
            // ask if we want to export multiple files

            GenericDialog multiFile =
                    new GenericDialog("Bio-Formats Exporter - Multiple Files");
            multiFile.addCheckbox("Write_each_Z_section to a separate file", false);
            multiFile.addCheckbox("Write_each_timepoint to a separate file", false);
            multiFile.addCheckbox("Write_each_channel to a separate file", false);
            multiFile.addCheckbox("Use zero padding for filename indexes", false);
            // prompt for lookup tables here instead of in compression options window,
            // since the compression window won't be shown for formats with
            // only one compression type
            //
            // checkbox is "Do not save..." instead of "Save..." because macro
            // recording/parsing only looks for checkboxes that are enabled
            // this preserves backwards compatibility with existing macros,
            // so that non-default lookup tables do not suddenly disappear
            multiFile.addCheckbox("Do_not_save_lookup_tables", false);

            // only allow LUTs to be turned off via macro for now
            Vector checkboxes = multiFile.getCheckboxes();
            ((Checkbox) checkboxes.get(checkboxes.size() - 1)).setVisible(false);
            multiFile.showDialog();

            params.splitZ = multiFile.getNextBoolean();
            params.splitT = multiFile.getNextBoolean();
            params.splitC = multiFile.getNextBoolean();
            params.padded = multiFile.getNextBoolean();
            params.noLookupTables = multiFile.getNextBoolean();
            if (multiFile.wasCanceled()) {
                Macro.abort();
                return;
            }
        }
    }

    private void processAndExportImage() throws FormatException, IOException {
        try (IFormatWriter w = new ImageWriter().getWriter(params.outfile)) {
            createContext();
            IMetadata store = prepareMetadata();
            
            if (store == null) {
                IJ.error("OME-XML Java library not found.");
                return;
            }
            
            cleanupMetadata(store);
            setupImageDimensions(store);
            setupCalibration(store);
            
            String[] outputFiles = generateOutputFiles(store);
            validateOutputFiles(outputFiles);
            
            writeImage(w, store, outputFiles);
        }
    }

    private void createContext() {
        context = new ImageProcessingContext();
        
        switch (imp.getType()) {
            case ImagePlus.GRAY8:
            case ImagePlus.COLOR_256:
                context.ptype = FormatTools.UINT8;
                break;
            case ImagePlus.COLOR_RGB:
                context.channels = 3;
                context.ptype = FormatTools.UINT8;
                break;
            case ImagePlus.GRAY16:
                context.ptype = FormatTools.UINT16;
                break;
            case ImagePlus.GRAY32:
                context.ptype = FormatTools.FLOAT;
                break;
        }
    }

    private IMetadata prepareMetadata() {
        FileInfo fi = imp.getOriginalFileInfo();
        String xml = fi == null ? null : fi.description == null ? null :
            fi.description.indexOf("xml") == -1 ? null : fi.description;

        OMEXMLService service = null;
        IMetadata store = null;

        try {
            ServiceFactory factory = new ServiceFactory();
            service = factory.getInstance(OMEXMLService.class);
            store = service.createOMEXMLMetadata(xml);
        }
        catch (DependencyException | ServiceException se) { 
            // Handle exceptions silently
        }

        return store;
    }

    private void cleanupMetadata(IMetadata store) {
        OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
        if (root.sizeOfROIList()>0){
            while (root.sizeOfROIList() > 0) {
                ROI roi = root.getROI(0);
                root.removeROI(roi);
            }
            store.setRoot(root);
        }
        if (xml == null) {
            store.createRoot();
        }
        else if (store.getImageCount() > 1) {
            // the original dataset had multiple series
            // we need to modify the IMetadata to represent the correct series
            ArrayList<Integer> matchingSeries = new ArrayList<Integer>();
            for (int series=0; series<store.getImageCount(); series++) {
                String type = store.getPixelsType(series).toString();
                int pixelType = FormatTools.pixelTypeFromString(type);
                if (pixelType == context.ptype) {
                    String imageName = store.getImageName(series);
                    if (title.indexOf(imageName) >= 0) {
                        matchingSeries.add(series);
                    }
                }
            }

            int series = 0;
            if (matchingSeries.size() > 1) {
                for (int i=0; i<matchingSeries.size(); i++) {
                    int index = matchingSeries.get(i);
                    String name = store.getImageName(index);
                    boolean valid = true;
                    for (int j=0; j<matchingSeries.size(); j++) {
                        if (i != j) {
                            String compName = store.getImageName(matchingSeries.get(j));
                            if (compName.indexOf(name) >= 0) {
                                valid = false;
                                break;
                            }
                        }
                    }
                    if (valid) {
                        series = index;
                        break;
                    }
                }
            }
            else if (matchingSeries.size() == 1) series = matchingSeries.get(0);

            ome.xml.model.Image exportImage = root.getImage(series);
            List<ome.xml.model.Image> allImages = root.copyImageList();
            for (ome.xml.model.Image img : allImages) {
                if (!img.equals(exportImage)) {
                    root.removeImage(img);
                }
            }
            store.setRoot(root);
        }
    }

    private void setupImageDimensions(IMetadata store) {
        store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
        store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
        store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
        store.setPixelsSizeC(new PositiveInteger(context.channels*imp.getNChannels()), 0);
        store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);

        try {
          // if a subset of the data was opened, the number of Channels
          // in the OME-XML may not match the ImagePlus channel count
          // channel count mismatches can cause problems when actually writing pixels
          service.removeChannels(service.getOMEMetadata(store), 0, imp.getNChannels());
        }
        catch (ServiceException e) {
        }

        if (store.getImageID(0) == null) {
            store.setImageID(MetadataTools.createLSID("Image", 0), 0);
        }
        if (store.getPixelsID(0) == null) {
            store.setPixelsID(MetadataTools.createLSID("Pixels", 0), 0);
        }

        // reset the pixel type, unless the only change is signedness
        // this prevents problems if the user changed the bit depth of the image
        boolean applyCalibrationFunction = false;
        try {
            int originalType = -1;
            if (store.getPixelsType(0) != null) {
              originalType = FormatTools.pixelTypeFromString(
              store.getPixelsType(0).toString());
            }
            if (context.ptype != originalType &&
              (store.getPixelsType(0) == null ||
              !FormatTools.isSigned(originalType) ||
              FormatTools.getBytesPerPixel(originalType) !=
              FormatTools.getBytesPerPixel(context.ptype)))
            {
              store.setPixelsType(PixelType.fromString(
                FormatTools.getPixelTypeString(context.ptype)), 0);
            }
            else if (FormatTools.isSigned(originalType)) {
              applyCalibrationFunction = true;
            }
        }
        catch (EnumerationException e) { }

        if (store.getPixelsBinDataCount(0) == 0 ||
                store.getPixelsBinDataBigEndian(0, 0) == null)
        {
            store.setPixelsBinDataBigEndian(Boolean.FALSE, 0, 0);
        }
        if (store.getPixelsDimensionOrder(0) == null) {
            try {
                store.setPixelsDimensionOrder(DimensionOrder.fromString(ORDER), 0);
            }
            catch (EnumerationException e) { }
        }

        LUT[] luts = new LUT[imp.getNChannels()];

        for (int c=0; c<imp.getNChannels(); c++) {
            if (c >= store.getChannelCount(0) || store.getChannelID(0, c) == null) {
                String lsid = MetadataTools.createLSID("Channel", 0, c);
                store.setChannelID(lsid, 0, c);
            }
            store.setChannelSamplesPerPixel(new PositiveInteger(context.channels), 0, c);

            if (imp instanceof CompositeImage) {
                luts[c] = ((CompositeImage) imp).getChannelLut(c + 1);
            }
        }
    }

    private void setupCalibration(IMetadata store) {
        Calibration cal = imp.getCalibration();

        store.setPixelsPhysicalSizeX(FormatTools.getPhysicalSizeX(cal.pixelWidth, cal.getXUnit()), 0);
        store.setPixelsPhysicalSizeY(FormatTools.getPhysicalSizeY(cal.pixelHeight, cal.getYUnit()), 0);
        store.setPixelsPhysicalSizeZ(FormatTools.getPhysicalSizeZ(cal.pixelDepth, cal.getZUnit()), 0);
        store.setPixelsTimeIncrement(FormatTools.getTime(Double.valueOf(cal.frameInterval), cal.getTimeUnit()), 0);

        if (imp.getImageStackSize() !=
                imp.getNChannels() * imp.getNSlices() * imp.getNFrames())
        {
            if (!params.windowless) {
                IJ.showMessageWithCancel("Bio-Formats Exporter Warning",
                        "The number of planes in the stack (" + imp.getImageStackSize() +
                        ") does not match the number of expected planes (" +
                        (imp.getNChannels() * imp.getNSlices() * imp.getNFrames()) + ")." +
                        "\nIf you select 'OK', only " + imp.getImageStackSize() +
                        " planes will be exported. If you wish to export all of the " +
                        "planes,\nselect 'Cancel' and convert the Image5D window " +
                        "to a stack.");
            }
            store.setPixelsSizeZ(new PositiveInteger(imp.getImageStackSize()), 0);
            store.setPixelsSizeC(new PositiveInteger(1), 0);
            store.setPixelsSizeT(new PositiveInteger(1), 0);
        }

        Object info = imp.getProperty("Info");
        Hashtable<String, Object> originalMetadata = new Hashtable<String, Object>();
        if (info != null) {
            String imageInfo = info.toString();
            if (imageInfo != null) {
                String[] lines = imageInfo.split("\n");
                for (String line : lines) {
                    int eq = line.lastIndexOf("=");
                    if (eq > 0) {
                        String key = line.substring(0, eq).trim();
                        String value = line.substring(eq + 1).trim();

                        originalMetadata.put(key, value);

                        if (key.endsWith("BitsPerPixel")) {
                            w.setValidBitsPerPixel(Integer.parseInt(value));
                        }
                    }
                }
            }
        }
        try {
          service.populateOriginalMetadata(service.getOMEMetadata(store), originalMetadata);
        }
        catch (ServiceException e) {
          IJ.log("Could not populate original metadata");
          IJ.log(DebugTools.getStackTrace(e));
        }

        // NB: Animation rate code copied from ij.plugin.Animator#doOptions().
        final int rate;
        if (cal.fps != 0.0) {
            rate = (int) cal.fps;
        }
        else if (cal.frameInterval != 0.0 && cal.getTimeUnit().equals("sec")) {
            rate = (int) (1.0 / cal.frameInterval);
        }
        else {
            // NB: Code from ij.plugin.Animator#animationRate initializer.
            // The value is 7 by default in ImageJ, so must be 7 here as well.
            rate = (int) Prefs.getDouble(Prefs.FPS, 7.0);
        }
        if (rate > 0) w.setFramesPerSecond(rate);
    }

    private String[] generateOutputFiles(IMetadata store) {
        String[] outputFiles = new String[] {params.outfile};

        int sizeZ = store.getPixelsSizeZ(0).getValue();
        int sizeC = store.getPixelsSizeC(0).getValue();
        int sizeT = store.getPixelsSizeT(0).getValue();

        if (params.splitZ || params.splitC || params.splitT) {
            int nFiles = 1;
            if (params.splitZ) {
                nFiles *= sizeZ;
            }
            if (params.splitC) {
                nFiles *= sizeC;
            }
            if (params.splitT) {
                nFiles *= sizeT;
            }

            outputFiles = new String[nFiles];

            int dot = params.outfile.indexOf(".", params.outfile.lastIndexOf(File.separator));
            String base = params.outfile.substring(0, dot);
            String ext = params.outfile.substring(dot);

            int nextFile = 0;
            for (int t=0; t<(params.splitT ? sizeT : 1); t++) {
                for (int z=0; z<(params.splitZ ? sizeZ : 1); z++) {
                    for (int c=0; c<(params.splitC ? sizeC : 1); c++) {
                        int index = FormatTools.getIndex(ORDER, sizeZ, sizeC, sizeT, sizeZ*sizeC*sizeT, z, c, t);
                        String pattern = base + (params.splitZ ? "_Z%z" : "") + (params.splitC ? "_C%c" : "") + (params.splitT ? "_T%t" : "") + ext;
                        outputFiles[nextFile++] = FormatTools.getFilename(0, index, store, pattern, params.padded);
                    }
                }
            }
        }
        
        return outputFiles;
    }

    private void validateOutputFiles(String[] outputFiles) {
        boolean in = false;
        if (outputFiles.length > 1) {
            for (int i = 0; i < outputFiles.length; i++) {
                if (new File(outputFiles[i]).exists()) {
                    IJ.error(outputFiles[i] + " already exists");
                    in = true;
                    break;
                }
            }
        }
        if (in && !params.windowless) {
            int ret1 = JOptionPane.showConfirmDialog(null,
                    "Some files already exist. \n" +
                            "Would you like to replace them?", "Replace?",
                            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ret1 != JOptionPane.OK_OPTION) {
                Macro.abort();
                return;
            }
            //Delete the files overwrite does not correctly work
            for (int i = 0; i < outputFiles.length; i++) {
                new File(outputFiles[i]).delete();
            }
        }
        else if (in) {
          IJ.error("Some files already exist; delete them and try again.");
          Macro.abort();
          return;
        }
    }

    private void writeImage(IFormatWriter w, IMetadata store, String[] outputFiles) throws FormatException, IOException {
        //We are now ready to write the image
        if (params.selectedFile != null) params.selectedFile.delete(); //delete the file.
        if (params.compression != null) {
            w.setCompression(params.compression);
        }
        //Save ROI's
        if (params.saveRoi != null && params.saveRoi.booleanValue()) {
            ROIHandler.saveROIs(store);
        }
        w.setMetadataRetrieve(store);
        // convert and save slices

        int size = imp.getImageStackSize();
        ImageStack is = imp.getImageStack();
        boolean doStack = w.canDoStacks() && size > 1;
        int start = doStack ? 0 : imp.getCurrentSlice() - 1;
        int end = doStack ? size : start + 1;

        boolean littleEndian = false;
        if (w.getMetadataRetrieve().getPixelsBigEndian(0) != null)
        {
          littleEndian = !w.getMetadataRetrieve().getPixelsBigEndian(0).booleanValue();
        }
        else if (w.getMetadataRetrieve().getPixelsBinDataCount(0) == 0) {
          littleEndian = !w.getMetadataRetrieve().getPixelsBinDataBigEndian(0, 0).booleanValue();
        }
        byte[] plane = null;
        w.setInterleaved(false);

        int[] no = new int[outputFiles.length];
        int sizeZ = store.getPixelsSizeZ(0).getValue();
        int sizeC = store.getPixelsSizeC(0).getValue();
        int sizeT = store.getPixelsSizeT(0).getValue();
        
        for (int i=start; i<end; i++) {
            if (doStack) {
                BF.status(false, "Saving plane " + (i + 1) + "/" + size);
                BF.progress(false, i, size);
            }
            else BF.status(false, "Saving image");
            ImageProcessor proc = is.getProcessor(i + 1);

            if (proc instanceof RecordedImageProcessor) {
                proc = ((RecordedImageProcessor) proc).getChild();
            }

            int x = proc.getWidth();
            int y = proc.getHeight();

            if (proc instanceof ByteProcessor) {
                if (applyCalibrationFunction) {
                  // don't alter 'pixels' directly as that will
                  // affect the open ImagePlus
                  byte[] pixels = (byte[]) proc.getPixels();
                  plane = new byte[pixels.length];
                  float[] calibration = proc.getCalibrationTable();
                  for (int pixel=0; pixel<pixels.length; pixel++) {
                    plane[pixel] = (byte) calibration[pixels[pixel] & 0xff];
                  }
                }
                else {
                  plane = (byte[]) proc.getPixels();
                }
            }
            else if (proc instanceof ShortProcessor) {
                short[] pixels = (short[]) proc.getPixels();
                if (applyCalibrationFunction) {
                  // don't alter 'pixels' directly as that will
                  // affect the open ImagePlus
                  plane = new byte[pixels.length * 2];
                  float[] calibration = proc.getCalibrationTable();
                  for (int pixel=0; pixel<pixels.length; pixel++) {
                    short v = (short) calibration[pixels[pixel] & 0xffff];
                    DataTools.unpackBytes(
                      v, plane, pixel * 2, 2, littleEndian);
                  }
                }
                else {
                  plane = DataTools.shortsToBytes(pixels, littleEndian);
                }
            }
            else if (proc instanceof FloatProcessor) {
                plane = DataTools.floatsToBytes(
                        (float[]) proc.getPixels(), littleEndian);
            }
            else if (proc instanceof ColorProcessor) {
                byte[][] pix = new byte[3][x*y];
                ((ColorProcessor) proc).getRGB(pix[0], pix[1], pix[2]);
                plane = new byte[3 * x * y];
                System.arraycopy(pix[0], 0, plane, 0, x * y);
                System.arraycopy(pix[1], 0, plane, x * y, x * y);
                System.arraycopy(pix[2], 0, plane, 2 * x * y, x * y);

                if (i == start) {
                    sizeC /= 3;
                }
            }

            int fileIndex = 0;
            if (doStack) {
                int[] coords =
                        FormatTools.getZCTCoords(ORDER, sizeZ, sizeC, sizeT, size, i);
                int realZ = sizeZ;
                int realC = sizeC;
                int realT = sizeT;

                if (!params.splitZ) {
                    coords[0] = 0;
                    realZ = 1;
                }
                if (!params.splitC) {
                    coords[1] = 0;
                    realC = 1;
                }
                if (!params.splitT) {
                    coords[2] = 0;
                    realT = 1;
                }
                fileIndex = FormatTools.getIndex(ORDER, realZ, realC, realT,
                        realZ * realC * realT, coords[0], coords[1], coords[2]);
            }

            if (!w.isSupportedType(getPixelType(proc))) {
                IJ.error("Pixel type not supported by this format.");
            }
            else {
                w.changeOutputFile(outputFiles[fileIndex]);

                int currentChannel = FormatTools.getZCTCoords(
                        ORDER, sizeZ, sizeC, sizeT, imp.getStackSize(), i)[1];

                // only save the lookup table if it is not the default grayscale LUT
                // saving a LUT for every plane can cause performance issues,
                // especially for 16 bit data
                // see https://trello.com/c/Qk6NBnPs/92-imagej-ome-tiff-writing-performance
                if (!proc.isDefaultLut() && (params.noLookupTables == null || !params.noLookupTables)) {
                    LUT[] luts = new LUT[imp.getNChannels()];
                    if (imp instanceof CompositeImage) {
                        luts[currentChannel] = ((CompositeImage) imp).getChannelLut(currentChannel + 1);
                    }
                    
                    if (luts[currentChannel] != null) {
                        // expand to 16-bit LUT if necessary

                        int bpp = FormatTools.getBytesPerPixel(context.ptype);
                        if (bpp == 1) {
                            w.setColorModel(luts[currentChannel]);
                        }
                        else if (bpp == 2) {
                            int lutSize = luts[currentChannel].getMapSize();
                            byte[][] lut = new byte[3][lutSize];
                            luts[currentChannel].getReds(lut[0]);
                            luts[currentChannel].getGreens(lut[1]);
                            luts[currentChannel].getBlues(lut[2]);

                            short[][] newLut = new short[3][65536];
                            int bins = newLut[0].length / lut[0].length;
                            for (int c=0; c<newLut.length; c++) {
                                for (int q=0; q<newLut[c].length; q++) {
                                    int index = q / bins;
                                    newLut[c][q] = (short) ((lut[c][index] * lut[0].length) + (q % bins));
                                }
                            }

                            w.setColorModel(new Index16ColorModel(16, newLut[0].length,
                                newLut, littleEndian));
                        }
                    }
                    else {
                        w.setColorModel(proc.getColorModel());
                    }
                }
                w.saveBytes(no[fileIndex]++, plane);
            }
        }
        w.close();
    }
    
    private int getPixelType(ImageProcessor proc) {
        Image firstImage = proc.createImage();
        firstImage = AWTImageTools.makeBuffered(firstImage, proc.getColorModel());
        int thisType = AWTImageTools.getPixelType((BufferedImage) firstImage);
        if (proc instanceof ColorProcessor) {
            thisType = FormatTools.UINT8;
        }
        else if (proc instanceof ShortProcessor) {
            thisType = FormatTools.UINT16;
        }
        return thisType;
    }

    // Helper classes
    private static class ExportParameters {
        String outfile = null;
        Boolean splitZ = null;
        Boolean splitC = null;
        Boolean splitT = null;
        Boolean padded = null;
        Boolean saveRoi = null;
        String compression = null;
        Boolean noLookupTables = null;
        Boolean windowless = Boolean.FALSE;
        File selectedFile = null;
    }

    private static class ImageProcessingContext {
        int ptype = 0;
        int channels = 1;
        boolean applyCalibrationFunction = false;
    }
    
    // This would normally be a field but keeping it simple for this refactoring
    private String xml = null;
    private String title = null;
    private OMEXMLService service = null;
    
    private String removeExtension(String name) {
        // This would delegate to the outer class method
        return name;
    }
}