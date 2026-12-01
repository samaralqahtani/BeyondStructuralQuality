public void run() {
    ExportOptions options = readOptions();
    selectImage(options.imageId);

    OutputSelection output = resolveOutput(options);
    if (output == null) {
        return;
    }

    configureSplitOptions(options);
    if (options.cancelled) {
        return;
    }

    try (IFormatWriter writer = new ImageWriter().getWriter(output.path)) {
        ExportMetadata metadata = createMetadata(writer);
        if (metadata == null) {
            return;
        }

        String[] outputFiles = createOutputFiles(output.path, metadata.store, options);
        adjustMetadataForSplitFiles(writer, metadata.store, options);

        int pixelType = getWriterPixelType();
        if (!writer.isSupportedType(pixelType)) {
            IJ.error("Pixel type (" + FormatTools.getPixelTypeString(pixelType) +
                ") not supported by this format.");
            return;
        }

        if (!configureWriterOptions(writer, options)) {
            return;
        }
        if (!confirmOverwrite(outputFiles, options.windowless)) {
            return;
        }

        if (output.file != null) {
            output.file.delete();
        }
        if (options.compression != null) {
            writer.setCompression(options.compression);
        }
        if (Boolean.TRUE.equals(options.saveRoi)) {
            ROIHandler.saveROIs(metadata.store);
        }

        writer.setMetadataRetrieve(metadata.store);
        writePixels(writer, outputFiles, metadata, options, pixelType);
    }
    catch (FormatException | IOException e) {
        WindowTools.reportException(e);
    }
}

private ExportOptions readOptions() {
    ExportOptions options = new ExportOptions();

    if (plugin.arg != null) {
        options.outputPath = Macro.getValue(plugin.arg, "outfile", null);
        options.splitZ = getBooleanArgument(plugin.arg, "splitZ", null);
        options.splitC = getBooleanArgument(plugin.arg, "splitC", null);
        options.splitT = getBooleanArgument(plugin.arg, "splitT", null);
        options.padded = getBooleanArgument(plugin.arg, "padded", null);
        options.saveRoi = getBooleanArgument(plugin.arg, "saveRoi", null);
        options.windowless = Boolean.TRUE.equals(
            getBooleanArgument(plugin.arg, "windowless", Boolean.FALSE));
        options.skipLookupTables = getBooleanArgument(
            plugin.arg, "skip_luts", Boolean.FALSE);
        options.compression = Macro.getValue(plugin.arg, "compression", null);
        options.imageId = Macro.getValue(plugin.arg, "imageid", null);
        plugin.arg = null;
    }

    if (isEmpty(options.outputPath)) {
        String macroOptions = Macro.getOptions();
        if (macroOptions != null) {
            options.outputPath = Macro.getValue(macroOptions, "save", null);
        }
    }
    return options;
}

private Boolean getBooleanArgument(
    String arguments, String name, Boolean defaultValue)
{
    String value = Macro.getValue(arguments, name, null);
    return value == null ? defaultValue : Boolean.valueOf(value);
}

private void selectImage(String imageId) {
    if (imageId == null) {
        return;
    }

    try {
        ImagePlus selected = WindowManager.getImage(Integer.parseInt(imageId));
        if (selected != null) {
            imp = selected;
        }
    }
    catch (NumberFormatException ignored) {
        // Use the current ImagePlus.
    }
}

private OutputSelection resolveOutput(ExportOptions options) {
    if (options.windowless && isEmpty(options.outputPath)) {
        options.outputPath = createWindowlessOutputPath();
    }

    if (!isEmpty(options.outputPath)) {
        return new OutputSelection(options.outputPath, new File(options.outputPath));
    }
    return chooseOutputFile();
}

private String createWindowlessOutputPath() {
    File temporaryFile = null;
    try {
        String baseName = removeExtension(imp.getTitle());
        String outputName = baseName + ".ome.tif";
        temporaryFile = File.createTempFile(baseName, ".ome.tif");

        File directory = temporaryFile.getParentFile();
        deleteNamedFile(directory, outputName);

        String path = new File(directory, outputName).getAbsolutePath();
        if (Recorder.record) {
            Recorder.recordPath("outputfile", path);
        }
        IJ.log("exporter outputfile " + path);
        return path;
    }
    catch (Exception ignored) {
        return null;
    }
    finally {
        if (temporaryFile != null) {
            temporaryFile.delete();
        }
    }
}

private void deleteNamedFile(File directory, String name) {
    File[] files = directory == null ? null : directory.listFiles();
    if (files == null) {
        return;
    }

    for (File file : files) {
        if (file.getName().equals(name)) {
            file.delete();
            return;
        }
    }
}

private OutputSelection chooseOutputFile() {
    JFileChooser chooser = GUITools.buildFileChooser(new ImageWriter(), false);
    chooser.setDialogTitle("Bio-Formats Exporter");

    String defaultDirectory = OpenDialog.getDefaultDirectory();
    if (defaultDirectory != null) {
        chooser.setCurrentDirectory(new File(defaultDirectory));
    }
    selectDefaultFileFilter(chooser);

    if (chooser.showSaveDialog(IJ.getInstance()) != JFileChooser.APPROVE_OPTION) {
        Macro.abort();
        return null;
    }

    File selected = ensureSelectedExtension(chooser, chooser.getSelectedFile());
    if (selected == null || !confirmReplace(chooser, selected)) {
        Macro.abort();
        return null;
    }

    String directory = selected.getParent();
    if (directory == null) {
        directory = chooser.getCurrentDirectory().getPath();
    }
    directory += File.separator;

    String name = selected.getName();
    OpenDialog.setDefaultDirectory(directory);
    if (Recorder.record) {
        Recorder.recordPath("save", directory + name);
    }

    return new OutputSelection(
        new File(directory, name).getAbsolutePath(), selected);
}

private void selectDefaultFileFilter(JFileChooser chooser) {
    FileFilter defaultFilter = null;
    FileFilter[] filters = chooser.getChoosableFileFilters();

    for (int i = 0; i < filters.length; i++) {
        if (!(filters[i] instanceof ExtensionFileFilter)) {
            continue;
        }

        ExtensionFileFilter extensionFilter =
            (ExtensionFileFilter) filters[i];
        if (defaultFilter == null ||
            "ome.tif".equals(extensionFilter.getExtension()))
        {
            defaultFilter = extensionFilter;
        }
        if ("ome.tif".equals(extensionFilter.getExtension())) {
            break;
        }
    }

    if (defaultFilter != null) {
        chooser.setFileFilter(defaultFilter);
    }
}

private File ensureSelectedExtension(JFileChooser chooser, File selected) {
    if (selected == null || selected.exists()) {
        return selected;
    }

    FileFilter filter = chooser.getFileFilter();
    if (!(filter instanceof ExtensionFileFilter)) {
        return selected;
    }

    String[] extensions = ((ExtensionFileFilter) filter).getExtensions();
    if (extensions.length == 0) {
        return selected;
    }

    String lowerName = selected.getName().toLowerCase();
    for (String extension : extensions) {
        if (lowerName.endsWith("." + extension.toLowerCase())) {
            return selected;
        }
    }
    return new File(selected.getAbsolutePath() + "." + extensions[0]);
}

private boolean confirmReplace(JFileChooser chooser, File file) {
    if (!file.exists()) {
        return true;
    }

    int result = JOptionPane.showConfirmDialog(
        chooser,
        "The file " + file.getName() + " already exists. \n" +
            "Would you like to replace it?",
        "Replace?",
        JOptionPane.YES_NO_OPTION,
        JOptionPane.WARNING_MESSAGE);
    return result == JOptionPane.OK_OPTION;
}

private void configureSplitOptions(ExportOptions options) {
    if (options.windowless) {
        options.splitZ = valueOrFalse(options.splitZ);
        options.splitC = valueOrFalse(options.splitC);
        options.splitT = valueOrFalse(options.splitT);
        options.padded = valueOrFalse(options.padded);
        options.skipLookupTables = valueOrFalse(options.skipLookupTables);
        return;
    }

    if (options.splitZ != null &&
        options.splitC != null &&
        options.splitT != null)
    {
        options.padded = valueOrFalse(options.padded);
        options.skipLookupTables = valueOrFalse(options.skipLookupTables);
        return;
    }

    GenericDialog dialog =
        new GenericDialog("Bio-Formats Exporter - Multiple Files");
    dialog.addCheckbox("Write_each_Z_section to a separate file", false);
    dialog.addCheckbox("Write_each_timepoint to a separate file", false);
    dialog.addCheckbox("Write_each_channel to a separate file", false);
    dialog.addCheckbox("Use zero padding for filename indexes", false);
    dialog.addCheckbox("Do_not_save_lookup_tables", false);

    Vector checkboxes = dialog.getCheckboxes();
    ((Checkbox) checkboxes.get(checkboxes.size() - 1)).setVisible(false);

    dialog.showDialog();
    if (dialog.wasCanceled()) {
        options.cancelled = true;
        return;
    }

    options.splitZ = dialog.getNextBoolean();
    options.splitT = dialog.getNextBoolean();
    options.splitC = dialog.getNextBoolean();
    options.padded = dialog.getNextBoolean();
    options.skipLookupTables = dialog.getNextBoolean();
}

private Boolean valueOrFalse(Boolean value) {
    return value == null ? Boolean.FALSE : value;
}

private ExportMetadata createMetadata(IFormatWriter writer) {
    PixelDescription pixels = getPixelDescription();
    writer.setWriteSequentially(true);

    String xml = getOriginalXml();
    OMEXMLService service = createOMEXMLService();
    if (service == null) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }

    IMetadata store;
    try {
        store = service.createOMEXMLMetadata(xml);
    }
    catch (ServiceException e) {
        IJ.error("Could not create OME-XML metadata.");
        return null;
    }

    if (store == null) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }

    prepareMetadataRoot(store, xml, pixels.pixelType);
    configurePixelDimensions(store, pixels.samplesPerPixel);
    removeExtraChannels(service, store);
    ensureMetadataIds(store);

    boolean applyCalibration =
        configurePixelType(store, pixels.pixelType);
    configureByteOrderAndDimensionOrder(store);

    LUT[] luts = configureChannels(store, pixels.samplesPerPixel);
    Calibration calibration = imp.getCalibration();
    configureCalibration(store, calibration);
    correctInconsistentStackDimensions(store);
    populateOriginalMetadata(writer, service, store);
    configureFrameRate(writer, calibration);

    return new ExportMetadata(
        store, luts, applyCalibration,
        store.getPixelsSizeZ(0).getValue(),
        store.getPixelsSizeC(0).getValue(),
        store.getPixelsSizeT(0).getValue());
}

private PixelDescription getPixelDescription() {
    switch (imp.getType()) {
        case ImagePlus.GRAY8:
        case ImagePlus.COLOR_256:
            return new PixelDescription(FormatTools.UINT8, 1);
        case ImagePlus.COLOR_RGB:
            return new PixelDescription(FormatTools.UINT8, 3);
        case ImagePlus.GRAY16:
            return new PixelDescription(FormatTools.UINT16, 1);
        case ImagePlus.GRAY32:
            return new PixelDescription(FormatTools.FLOAT, 1);
        default:
            return new PixelDescription(FormatTools.UINT8, 1);
    }
}

private String getOriginalXml() {
    FileInfo fileInfo = imp.getOriginalFileInfo();
    if (fileInfo == null || fileInfo.description == null) {
        return null;
    }
    return fileInfo.description.contains("xml") ? fileInfo.description : null;
}

private OMEXMLService createOMEXMLService() {
    try {
        return new ServiceFactory().getInstance(OMEXMLService.class);
    }
    catch (DependencyException | ServiceException e) {
        return null;
    }
}

private void prepareMetadataRoot(
    IMetadata store, String xml, int pixelType)
{
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    removeExistingRois(root);
    store.setRoot(root);

    if (xml == null) {
        store.createRoot();
    }
    else if (store.getImageCount() > 1) {
        retainMatchingSeries(store, root, pixelType);
    }
}

private void removeExistingRois(OMEXMLMetadataRoot root) {
    while (root.sizeOfROIList() > 0) {
        root.removeROI(root.getROI(0));
    }
}

private void retainMatchingSeries(
    IMetadata store, OMEXMLMetadataRoot root, int pixelType)
{
    List<Integer> matches = findMatchingSeries(store, pixelType);
    int selectedSeries = selectBestSeries(store, matches);

    ome.xml.model.Image exportImage = root.getImage(selectedSeries);
    List<ome.xml.model.Image> images = root.copyImageList();
    for (ome.xml.model.Image image : images) {
        if (!image.equals(exportImage)) {
            root.removeImage(image);
        }
    }
    store.setRoot(root);
}

private List<Integer> findMatchingSeries(
    IMetadata store, int expectedPixelType)
{
    List<Integer> matches = new ArrayList<Integer>();
    String title = imp.getTitle();

    for (int series = 0; series < store.getImageCount(); series++) {
        if (store.getPixelsType(series) == null) {
            continue;
        }

        int pixelType = FormatTools.pixelTypeFromString(
            store.getPixelsType(series).toString());
        String imageName = store.getImageName(series);

        if (pixelType == expectedPixelType &&
            imageName != null &&
            title.contains(imageName))
        {
            matches.add(series);
        }
    }
    return matches;
}

private int selectBestSeries(
    IMetadata store, List<Integer> matchingSeries)
{
    if (matchingSeries.size() == 1) {
        return matchingSeries.get(0);
    }
    if (matchingSeries.size() < 2) {
        return 0;
    }

    for (Integer candidate : matchingSeries) {
        String candidateName = store.getImageName(candidate);
        boolean containedByAnotherName = false;

        for (Integer other : matchingSeries) {
            if (!candidate.equals(other)) {
                String otherName = store.getImageName(other);
                if (otherName != null &&
                    candidateName != null &&
                    otherName.contains(candidateName))
                {
                    containedByAnotherName = true;
                    break;
                }
            }
        }

        if (!containedByAnotherName) {
            return candidate;
        }
    }
    return 0;
}

private void configurePixelDimensions(
    IMetadata store, int samplesPerPixel)
{
    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(
        new PositiveInteger(samplesPerPixel * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
}

private void removeExtraChannels(
    OMEXMLService service, IMetadata store)
{
    try {
        service.removeChannels(
            service.getOMEMetadata(store), 0, imp.getNChannels());
    }
    catch (ServiceException ignored) {
        // Existing metadata remains usable.
    }
}

private void ensureMetadataIds(IMetadata store) {
    if (store.getImageID(0) == null) {
        store.setImageID(MetadataTools.createLSID("Image", 0), 0);
    }
    if (store.getPixelsID(0) == null) {
        store.setPixelsID(MetadataTools.createLSID("Pixels", 0), 0);
    }
}

private boolean configurePixelType(
    IMetadata store, int newPixelType)
{
    try {
        int originalType = store.getPixelsType(0) == null
            ? -1
            : FormatTools.pixelTypeFromString(
                store.getPixelsType(0).toString());

        if (shouldReplacePixelType(store, originalType, newPixelType)) {
            store.setPixelsType(
                PixelType.fromString(
                    FormatTools.getPixelTypeString(newPixelType)),
                0);
            return false;
        }
        return FormatTools.isSigned(originalType);
    }
    catch (EnumerationException e) {
        return false;
    }
}

private boolean shouldReplacePixelType(
    IMetadata store, int originalType, int newPixelType)
{
    if (newPixelType == originalType) {
        return false;
    }
    return store.getPixelsType(0) == null ||
        !FormatTools.isSigned(originalType) ||
        FormatTools.getBytesPerPixel(originalType) !=
            FormatTools.getBytesPerPixel(newPixelType);
}

private void configureByteOrderAndDimensionOrder(IMetadata store) {
    if (store.getPixelsBinDataCount(0) == 0 ||
        store.getPixelsBinDataBigEndian(0, 0) == null)
    {
        store.setPixelsBinDataBigEndian(Boolean.FALSE, 0, 0);
    }

    if (store.getPixelsDimensionOrder(0) == null) {
        try {
            store.setPixelsDimensionOrder(
                DimensionOrder.fromString(ORDER), 0);
        }
        catch (EnumerationException ignored) {
            // Retain library default.
        }
    }
}

private LUT[] configureChannels(
    IMetadata store, int samplesPerPixel)
{
    LUT[] luts = new LUT[imp.getNChannels()];

    for (int channel = 0; channel < imp.getNChannels(); channel++) {
        if (channel >= store.getChannelCount(0) ||
            store.getChannelID(0, channel) == null)
        {
            store.setChannelID(
                MetadataTools.createLSID("Channel", 0, channel),
                0, channel);
        }

        store.setChannelSamplesPerPixel(
            new PositiveInteger(samplesPerPixel), 0, channel);

        if (imp instanceof CompositeImage) {
            luts[channel] =
                ((CompositeImage) imp).getChannelLut(channel + 1);
        }
    }
    return luts;
}

private void configureCalibration(
    IMetadata store, Calibration calibration)
{
    store.setPixelsPhysicalSizeX(
        FormatTools.getPhysicalSizeX(
            calibration.pixelWidth, calibration.getXUnit()), 0);
    store.setPixelsPhysicalSizeY(
        FormatTools.getPhysicalSizeY(
            calibration.pixelHeight, calibration.getYUnit()), 0);
    store.setPixelsPhysicalSizeZ(
        FormatTools.getPhysicalSizeZ(
            calibration.pixelDepth, calibration.getZUnit()), 0);
    store.setPixelsTimeIncrement(
        FormatTools.getTime(
            Double.valueOf(calibration.frameInterval),
            calibration.getTimeUnit()),
        0);
}

private void correctInconsistentStackDimensions(IMetadata store) {
    int expectedPlanes =
        imp.getNChannels() * imp.getNSlices() * imp.getNFrames();
    int actualPlanes = imp.getImageStackSize();

    if (actualPlanes == expectedPlanes) {
        return;
    }

    IJ.showMessageWithCancel(
        "Bio-Formats Exporter Warning",
        "The number of planes in the stack (" + actualPlanes +
            ") does not match the number of expected planes (" +
            expectedPlanes + ")." +
            "\nIf you select 'OK', only " + actualPlanes +
            " planes will be exported. If you wish to export all of the " +
            "planes,\nselect 'Cancel' and convert the Image5D window " +
            "to a stack.");

    store.setPixelsSizeZ(new PositiveInteger(actualPlanes), 0);
    store.setPixelsSizeC(new PositiveInteger(1), 0);
    store.setPixelsSizeT(new PositiveInteger(1), 0);
}

private void populateOriginalMetadata(
    IFormatWriter writer, OMEXMLService service, IMetadata store)
{
    Hashtable<String, Object> metadata =
        new Hashtable<String, Object>();
    Object info = imp.getProperty("Info");

    if (info != null) {
        parseOriginalMetadata(info.toString(), metadata, writer);
    }

    try {
        service.populateOriginalMetadata(
            service.getOMEMetadata(store), metadata);
    }
    catch (ServiceException e) {
        IJ.log("Could not populate original metadata");
        IJ.log(DebugTools.getStackTrace(e));
    }
}

private void parseOriginalMetadata(
    String imageInfo,
    Hashtable<String, Object> metadata,
    IFormatWriter writer)
{
    for (String line : imageInfo.split("\n")) {
        int separator = line.lastIndexOf('=');
        if (separator <= 0) {
            continue;
        }

        String key = line.substring(0, separator).trim();
        String value = line.substring(separator + 1).trim();
        metadata.put(key, value);

        if (key.endsWith("BitsPerPixel")) {
            try {
                writer.setValidBitsPerPixel(Integer.parseInt(value));
            }
            catch (NumberFormatException ignored) {
                // Ignore malformed original metadata.
            }
        }
    }
}

private void configureFrameRate(
    IFormatWriter writer, Calibration calibration)
{
    int rate;
    if (calibration.fps != 0.0) {
        rate = (int) calibration.fps;
    }
    else if (calibration.frameInterval != 0.0 &&
        "sec".equals(calibration.getTimeUnit()))
    {
        rate = (int) (1.0 / calibration.frameInterval);
    }
    else {
        rate = (int) Prefs.getDouble(Prefs.FPS, 7.0);
    }

    if (rate > 0) {
        writer.setFramesPerSecond(rate);
    }
}

private String[] createOutputFiles(
    String outputPath, IMetadata store, ExportOptions options)
{
    if (!isSplitEnabled(options)) {
        return new String[] { outputPath };
    }

    int sizeZ = store.getPixelsSizeZ(0).getValue();
    int sizeC = store.getPixelsSizeC(0).getValue();
    int sizeT = store.getPixelsSizeT(0).getValue();

    int fileCount =
        (options.splitZ ? sizeZ : 1) *
        (options.splitC ? sizeC : 1) *
        (options.splitT ? sizeT : 1);

    String[] files = new String[fileCount];
    String[] pathParts = splitPathAndExtension(outputPath);
    String pattern = pathParts[0] +
        (options.splitZ ? "_Z%z" : "") +
        (options.splitC ? "_C%c" : "") +
        (options.splitT ? "_T%t" : "") +
        pathParts[1];

    int nextFile = 0;
    for (int t = 0; t < (options.splitT ? sizeT : 1); t++) {
        for (int z = 0; z < (options.splitZ ? sizeZ : 1); z++) {
            for (int c = 0; c < (options.splitC ? sizeC : 1); c++) {
                int index = FormatTools.getIndex(
                    ORDER, sizeZ, sizeC, sizeT,
                    sizeZ * sizeC * sizeT, z, c, t);
                files[nextFile++] = FormatTools.getFilename(
                    0, index, store, pattern, options.padded);
            }
        }
    }
    return files;
}

private String[] splitPathAndExtension(String path) {
    int separator = path.lastIndexOf(File.separator);
    int dot = path.indexOf('.', separator + 1);
    if (dot < 0) {
        return new String[] { path, "" };
    }
    return new String[] {
        path.substring(0, dot),
        path.substring(dot)
    };
}

private boolean isSplitEnabled(ExportOptions options) {
    return options.splitZ || options.splitC || options.splitT;
}

private void adjustMetadataForSplitFiles(
    IFormatWriter writer, IMetadata store, ExportOptions options)
{
    if (writer.getFormat().startsWith("OME")) {
        return;
    }
    if (options.splitZ) {
        store.setPixelsSizeZ(new PositiveInteger(1), 0);
    }
    if (options.splitC) {
        store.setPixelsSizeC(new PositiveInteger(1), 0);
    }
    if (options.splitT) {
        store.setPixelsSizeT(new PositiveInteger(1), 0);
    }
}

private int getWriterPixelType() {
    ImageProcessor processor = imp.getImageStack().getProcessor(1);
    Image image = processor.createImage();
    image = AWTImageTools.makeBuffered(image, processor.getColorModel());

    if (processor instanceof ColorProcessor) {
        return FormatTools.UINT8;
    }
    if (processor instanceof ShortProcessor) {
        return FormatTools.UINT16;
    }
    return AWTImageTools.getPixelType((BufferedImage) image);
}

private boolean configureWriterOptions(
    IFormatWriter writer, ExportOptions options)
{
    String[] codecs = writer.getCompressionTypes();
    if (codecs == null || codecs.length <= 1) {
        return true;
    }

    if (contains(codecs, options.compression)) {
        return true;
    }
    if (options.windowless) {
        return true;
    }

    GenericDialog dialog =
        new GenericDialog("Bio-Formats Exporter Options");
    dialog.addChoice("Compression type: ", codecs, codecs[0]);
    dialog.addCheckbox(
        "Export ROIs",
        options.saveRoi == null || options.saveRoi.booleanValue());
    dialog.showDialog();

    if (dialog.wasCanceled()) {
        return false;
    }

    options.saveRoi = dialog.getNextBoolean();
    options.compression = dialog.getNextChoice();
    return true;
}

private boolean contains(String[] values, String expected) {
    if (expected == null) {
        return false;
    }
    for (String value : values) {
        if (value.equals(expected)) {
            return true;
        }
    }
    return false;
}

private boolean confirmOverwrite(
    String[] outputFiles, boolean windowless)
{
    if (outputFiles.length <= 1 || !anyFileExists(outputFiles)) {
        return true;
    }

    if (windowless) {
        IJ.error("Some files already exist; delete them and try again.");
        return false;
    }

    int result = JOptionPane.showConfirmDialog(
        null,
        "Some files already exist. \nWould you like to replace them?",
        "Replace?",
        JOptionPane.YES_NO_OPTION,
        JOptionPane.WARNING_MESSAGE);

    if (result != JOptionPane.OK_OPTION) {
        return false;
    }

    for (String outputFile : outputFiles) {
        new File(outputFile).delete();
    }
    return true;
}

private boolean anyFileExists(String[] outputFiles) {
    for (String outputFile : outputFiles) {
        if (new File(outputFile).exists()) {
            IJ.error(outputFile + " already exists");
            return true;
        }
    }
    return false;
}

private void writePixels(
    IFormatWriter writer,
    String[] outputFiles,
    ExportMetadata metadata,
    ExportOptions options,
    int pixelType)
    throws FormatException, IOException
{
    int stackSize = imp.getImageStackSize();
    ImageStack stack = imp.getImageStack();
    boolean writeStack = writer.canDoStacks() && stackSize > 1;
    int start = writeStack ? 0 : imp.getCurrentSlice() - 1;
    int end = writeStack ? stackSize : start + 1;
    boolean littleEndian = isLittleEndian(writer);

    writer.setInterleaved(false);
    int[] planeNumbers = new int[outputFiles.length];
    int effectiveSizeC = metadata.sizeC;

    for (int planeIndex = start; planeIndex < end; planeIndex++) {
        showProgress(writeStack, planeIndex, stackSize);

        ImageProcessor processor =
            unwrapProcessor(stack.getProcessor(planeIndex + 1));
        byte[] bytes = createPlaneBytes(
            processor, metadata.applyCalibration, littleEndian);

        if (processor instanceof ColorProcessor && planeIndex == start) {
            effectiveSizeC /= 3;
        }

        int fileIndex = getOutputFileIndex(
            planeIndex, stackSize, writeStack,
            metadata.sizeZ, effectiveSizeC, metadata.sizeT, options);

        writer.changeOutputFile(outputFiles[fileIndex]);
        applyLookupTable(
            writer, processor, metadata.luts, pixelType, littleEndian,
            planeIndex, metadata.sizeZ, effectiveSizeC, metadata.sizeT,
            options.skipLookupTables);

        writer.saveBytes(planeNumbers[fileIndex]++, bytes);
    }
}

private void showProgress(
    boolean writingStack, int planeIndex, int stackSize)
{
    if (writingStack) {
        BF.status(
            false,
            "Saving plane " + (planeIndex + 1) + "/" + stackSize);
        BF.progress(false, planeIndex, stackSize);
    }
    else {
        BF.status(false, "Saving image");
    }
}

private ImageProcessor unwrapProcessor(ImageProcessor processor) {
    if (processor instanceof RecordedImageProcessor) {
        return ((RecordedImageProcessor) processor).getChild();
    }
    return processor;
}

private byte[] createPlaneBytes(
    ImageProcessor processor,
    boolean applyCalibration,
    boolean littleEndian)
{
    if (processor instanceof ByteProcessor) {
        return createBytePlane(processor, applyCalibration);
    }
    if (processor instanceof ShortProcessor) {
        return createShortPlane(processor, applyCalibration, littleEndian);
    }
    if (processor instanceof FloatProcessor) {
        return DataTools.floatsToBytes(
            (float[]) processor.getPixels(), littleEndian);
    }
    if (processor instanceof ColorProcessor) {
        return createColorPlane((ColorProcessor) processor);
    }
    throw new IllegalArgumentException(
        "Unsupported processor type: " +
            processor.getClass().getName());
}

private byte[] createBytePlane(
    ImageProcessor processor, boolean applyCalibration)
{
    byte[] pixels = (byte[]) processor.getPixels();
    if (!applyCalibration) {
        return pixels;
    }

    byte[] calibrated = new byte[pixels.length];
    float[] table = processor.getCalibrationTable();
    for (int i = 0; i < pixels.length; i++) {
        calibrated[i] = (byte) table[pixels[i] & 0xff];
    }
    return calibrated;
}

private byte[] createShortPlane(
    ImageProcessor processor,
    boolean applyCalibration,
    boolean littleEndian)
{
    short[] pixels = (short[]) processor.getPixels();
    if (!applyCalibration) {
        return DataTools.shortsToBytes(pixels, littleEndian);
    }

    byte[] calibrated = new byte[pixels.length * 2];
    float[] table = processor.getCalibrationTable();
    for (int i = 0; i < pixels.length; i++) {
        short value = (short) table[pixels[i] & 0xffff];
        DataTools.unpackBytes(
            value, calibrated, i * 2, 2, littleEndian);
    }
    return calibrated;
}

private byte[] createColorPlane(ColorProcessor processor) {
    int planeSize = processor.getWidth() * processor.getHeight();
    byte[][] channels = new byte[3][planeSize];
    processor.getRGB(channels[0], channels[1], channels[2]);

    byte[] plane = new byte[planeSize * 3];
    System.arraycopy(channels[0], 0, plane, 0, planeSize);
    System.arraycopy(channels[1], 0, plane, planeSize, planeSize);
    System.arraycopy(channels[2], 0, plane, planeSize * 2, planeSize);
    return plane;
}

private boolean isLittleEndian(IFormatWriter writer) {
    Boolean bigEndian =
        writer.getMetadataRetrieve().getPixelsBigEndian(0);
    if (bigEndian != null) {
        return !bigEndian.booleanValue();
    }

    if (writer.getMetadataRetrieve().getPixelsBinDataCount(0) > 0) {
        Boolean binDataBigEndian =
            writer.getMetadataRetrieve()
                .getPixelsBinDataBigEndian(0, 0);
        return binDataBigEndian != null &&
            !binDataBigEndian.booleanValue();
    }
    return false;
}

private int getOutputFileIndex(
    int planeIndex,
    int stackSize,
    boolean writingStack,
    int sizeZ,
    int sizeC,
    int sizeT,
    ExportOptions options)
{
    if (!writingStack) {
        return 0;
    }

    int[] coordinates = FormatTools.getZCTCoords(
        ORDER, sizeZ, sizeC, sizeT, stackSize, planeIndex);
    int fileSizeZ = options.splitZ ? sizeZ : 1;
    int fileSizeC = options.splitC ? sizeC : 1;
    int fileSizeT = options.splitT ? sizeT : 1;

    if (!options.splitZ) {
        coordinates[0] = 0;
    }
    if (!options.splitC) {
        coordinates[1] = 0;
    }
    if (!options.splitT) {
        coordinates[2] = 0;
    }

    return FormatTools.getIndex(
        ORDER,
        fileSizeZ,
        fileSizeC,
        fileSizeT,
        fileSizeZ * fileSizeC * fileSizeT,
        coordinates[0],
        coordinates[1],
        coordinates[2]);
}

private void applyLookupTable(
    IFormatWriter writer,
    ImageProcessor processor,
    LUT[] luts,
    int pixelType,
    boolean littleEndian,
    int planeIndex,
    int sizeZ,
    int sizeC,
    int sizeT,
    Boolean skipLookupTables)
{
    if (processor.isDefaultLut() ||
        Boolean.TRUE.equals(skipLookupTables))
    {
        return;
    }

    int currentChannel = FormatTools.getZCTCoords(
        ORDER, sizeZ, sizeC, sizeT,
        imp.getStackSize(), planeIndex)[1];

    if (currentChannel < 0 || currentChannel >= luts.length) {
        return;
    }

    LUT lut = luts[currentChannel];
    if (lut == null) {
        writer.setColorModel(processor.getColorModel());
        return;
    }

    int bytesPerPixel = FormatTools.getBytesPerPixel(pixelType);
    if (bytesPerPixel == 1) {
        writer.setColorModel(lut);
    }
    else if (bytesPerPixel == 2) {
        writer.setColorModel(
            create16BitColorModel(lut, littleEndian));
    }
}

private Index16ColorModel create16BitColorModel(
    LUT source, boolean littleEndian)
{
    int sourceSize = source.getMapSize();
    byte[][] sourceLut = new byte[3][sourceSize];
    source.getReds(sourceLut[0]);
    source.getGreens(sourceLut[1]);
    source.getBlues(sourceLut[2]);

    short[][] expanded = new short[3][65536];
    int bins = expanded[0].length / sourceSize;

    for (int channel = 0; channel < expanded.length; channel++) {
        for (int index = 0; index < expanded[channel].length; index++) {
            int sourceIndex = index / bins;
            expanded[channel][index] = (short) (
                (sourceLut[channel][sourceIndex] & 0xff) * sourceSize +
                index % bins);
        }
    }

    return new Index16ColorModel(
        16, expanded[0].length, expanded, littleEndian);
}

private boolean isEmpty(String value) {
    return value == null || value.length() == 0;
}

private static final class ExportOptions {
    private String outputPath;
    private String compression;
    private String imageId;
    private Boolean splitZ;
    private Boolean splitC;
    private Boolean splitT;
    private Boolean padded;
    private Boolean saveRoi;
    private Boolean skipLookupTables;
    private boolean windowless;
    private boolean cancelled;
}

private static final class OutputSelection {
    private final String path;
    private final File file;

    private OutputSelection(String path, File file) {
        this.path = path;
        this.file = file;
    }
}

private static final class PixelDescription {
    private final int pixelType;
    private final int samplesPerPixel;

    private PixelDescription(int pixelType, int samplesPerPixel) {
        this.pixelType = pixelType;
        this.samplesPerPixel = samplesPerPixel;
    }
}

private static final class ExportMetadata {
    private final IMetadata store;
    private final LUT[] luts;
    private final boolean applyCalibration;
    private final int sizeZ;
    private final int sizeC;
    private final int sizeT;

    private ExportMetadata(
        IMetadata store,
        LUT[] luts,
        boolean applyCalibration,
        int sizeZ,
        int sizeC,
        int sizeT)
    {
        this.store = store;
        this.luts = luts;
        this.applyCalibration = applyCalibration;
        this.sizeZ = sizeZ;
        this.sizeC = sizeC;
        this.sizeT = sizeT;
    }
}