public void run() {
    ExportOptions options = readOptions();
    ExportTarget target = resolveTarget(options);
    if (target == null) {
        return;
    }

    normalizeOptions(options);

    if (!configureFileSplitting(options)) {
        return;
    }

    try (IFormatWriter writer = new ImageWriter().getWriter(target.path)) {
        exportImage(writer, target, options);
    }
    catch (FormatException | IOException e) {
        WindowTools.reportException(e);
    }
}

private ExportOptions readOptions() {
    ExportOptions options = new ExportOptions();

    if (plugin.arg != null) {
        options.outfile = Macro.getValue(plugin.arg, "outfile", null);
        options.splitZ = getBooleanMacroValue(plugin.arg, "splitZ", null);
        options.splitC = getBooleanMacroValue(plugin.arg, "splitC", null);
        options.splitT = getBooleanMacroValue(plugin.arg, "splitT", null);
        options.padded = getBooleanMacroValue(plugin.arg, "padded", null);
        options.saveRoi = getBooleanMacroValue(plugin.arg, "saveRoi", null);
        options.compression = Macro.getValue(plugin.arg, "compression", null);
        options.windowless = getBooleanMacroValue(
            plugin.arg, "windowless", Boolean.FALSE);
        options.noLookupTables = getBooleanMacroValue(
            plugin.arg, "skip_luts", Boolean.FALSE);

        selectImage(Macro.getValue(plugin.arg, "imageid", null));
        plugin.arg = null;
    }

    if (options.outfile == null) {
        String macroOptions = Macro.getOptions();
        if (macroOptions != null) {
            options.outfile = Macro.getValue(macroOptions, "save", null);
        }
    }
    return options;
}

private Boolean getBooleanMacroValue(
    String arguments, String key, Boolean defaultValue)
{
    String value = Macro.getValue(arguments, key, null);
    return value == null ? defaultValue : Boolean.valueOf(value);
}

private void selectImage(String imageId) {
    if (imageId == null) {
        return;
    }

    try {
        ImagePlus selectedImage =
            WindowManager.getImage(Integer.parseInt(imageId));
        if (selectedImage != null) {
            imp = selectedImage;
        }
    }
    catch (NumberFormatException ignored) {
        // Keep the current ImagePlus.
    }
}

private ExportTarget resolveTarget(ExportOptions options) {
    if (Boolean.TRUE.equals(options.windowless) && isEmpty(options.outfile)) {
        options.outfile = createWindowlessOutputPath();
    }

    if (!isEmpty(options.outfile)) {
        return new ExportTarget(options.outfile, new File(options.outfile));
    }

    return chooseOutputFile();
}

private String createWindowlessOutputPath() {
    File temporaryFile = null;
    try {
        String imageName = removeExtension(imp.getTitle());
        String outputName = imageName + ".ome.tif";
        String prefix = imageName.length() < 3
            ? (imageName + "___").substring(0, 3)
            : imageName;

        temporaryFile = File.createTempFile(prefix, ".ome.tif");
        File parent = temporaryFile.getParentFile();
        deleteFileNamed(parent, outputName);

        String path = new File(parent, outputName).getAbsolutePath();
        if (Recorder.record) {
            Recorder.recordPath("outputfile", path);
        }
        IJ.log("exporter outputfile " + path);
        return path;
    }
    catch (IOException ignored) {
        return null;
    }
    finally {
        if (temporaryFile != null) {
            temporaryFile.delete();
        }
    }
}

private void deleteFileNamed(File directory, String name) {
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

private ExportTarget chooseOutputFile() {
    JFileChooser chooser = GUITools.buildFileChooser(new ImageWriter(), false);
    chooser.setDialogTitle("Bio-Formats Exporter");

    String defaultDirectory = OpenDialog.getDefaultDirectory();
    if (defaultDirectory != null) {
        chooser.setCurrentDirectory(new File(defaultDirectory));
    }

    selectDefaultFileFilter(chooser);

    if (chooser.showSaveDialog(IJ.getInstance()) !=
        JFileChooser.APPROVE_OPTION)
    {
        Macro.abort();
        return null;
    }

    File selectedFile = applySelectedExtension(
        chooser.getSelectedFile(), chooser.getFileFilter());

    if (selectedFile.exists() && !confirmReplacement(chooser, selectedFile)) {
        Macro.abort();
        return null;
    }

    File parent = selectedFile.getParentFile();
    String directory = parent == null
        ? chooser.getCurrentDirectory().getPath() + File.separator
        : parent.getAbsolutePath() + File.separator;

    OpenDialog.setDefaultDirectory(directory);
    if (Recorder.record) {
        Recorder.recordPath("save", selectedFile.getAbsolutePath());
    }

    return new ExportTarget(selectedFile.getAbsolutePath(), selectedFile);
}

private void selectDefaultFileFilter(JFileChooser chooser) {
    FileFilter defaultFilter = null;
    FileFilter[] filters = chooser.getChoosableFileFilters();

    for (int i = 0; i < filters.length; i++) {
        if (!(filters[i] instanceof ExtensionFileFilter)) {
            continue;
        }

        ExtensionFileFilter filter = (ExtensionFileFilter) filters[i];
        if (i == 0 || "ome.tif".equals(filter.getExtension())) {
            defaultFilter = filter;
            break;
        }
    }

    if (defaultFilter != null) {
        chooser.setFileFilter(defaultFilter);
    }
}

private File applySelectedExtension(File file, FileFilter filter) {
    if (!(filter instanceof ExtensionFileFilter)) {
        return file;
    }

    String[] extensions = ((ExtensionFileFilter) filter).getExtensions();
    if (extensions.length == 0) {
        return file;
    }

    String lowerName = file.getName().toLowerCase();
    for (String extension : extensions) {
        if (lowerName.endsWith("." + extension.toLowerCase())) {
            return file;
        }
    }

    return new File(file.getAbsolutePath() + "." + extensions[0]);
}

private boolean confirmReplacement(JFileChooser chooser, File file) {
    int result = JOptionPane.showConfirmDialog(
        chooser,
        "The file " + file.getName() + " already exists. \n" +
            "Would you like to replace it?",
        "Replace?",
        JOptionPane.YES_NO_OPTION,
        JOptionPane.WARNING_MESSAGE);
    return result == JOptionPane.OK_OPTION;
}

private boolean isEmpty(String value) {
    return value == null || value.length() == 0;
}

private void normalizeOptions(ExportOptions options) {
    if (Boolean.TRUE.equals(options.windowless)) {
        if (options.splitZ == null) {
            options.splitZ = Boolean.FALSE;
        }
        if (options.splitC == null) {
            options.splitC = Boolean.FALSE;
        }
        if (options.splitT == null) {
            options.splitT = Boolean.FALSE;
        }
        if (options.padded == null) {
            options.padded = Boolean.FALSE;
        }
        if (options.noLookupTables == null) {
            options.noLookupTables = Boolean.FALSE;
        }
    }
}

private boolean configureFileSplitting(ExportOptions options) {
    if (options.splitZ != null &&
        options.splitC != null &&
        options.splitT != null)
    {
        if (options.padded == null) {
            options.padded = Boolean.FALSE;
        }
        if (options.noLookupTables == null) {
            options.noLookupTables = Boolean.FALSE;
        }
        return true;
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
        return false;
    }

    options.splitZ = dialog.getNextBoolean();
    options.splitT = dialog.getNextBoolean();
    options.splitC = dialog.getNextBoolean();
    options.padded = dialog.getNextBoolean();
    options.noLookupTables = dialog.getNextBoolean();
    return true;
}

private void exportImage(
    IFormatWriter writer, ExportTarget target, ExportOptions options)
    throws FormatException, IOException
{
    PixelLayout pixelLayout = determinePixelLayout();

    writer.setWriteSequentially(true);

    MetadataContext metadata = createMetadata(pixelLayout);
    if (metadata == null) {
        return;
    }

    configureMetadata(writer, metadata, pixelLayout);

    int sizeZ = metadata.store.getPixelsSizeZ(0).getValue();
    int sizeC = metadata.store.getPixelsSizeC(0).getValue();
    int sizeT = metadata.store.getPixelsSizeT(0).getValue();

    String[] outputFiles = createOutputFiles(
        target.path, metadata.store, sizeZ, sizeC, sizeT, options);

    adjustMetadataForSplitFiles(
        writer, metadata.store, options);

    ImageProcessor firstProcessor =
        imp.getImageStack().getProcessor(1);
    int outputPixelType = determineOutputPixelType(firstProcessor);

    if (!writer.isSupportedType(outputPixelType)) {
        IJ.error(
            "Pixel type (" +
            FormatTools.getPixelTypeString(outputPixelType) +
            ") not supported by this format.");
        return;
    }

    if (!configureCompression(writer, options)) {
        return;
    }

    if (!prepareOutputFiles(outputFiles, options.windowless)) {
        return;
    }

    target.file.delete();

    if (options.compression != null) {
        writer.setCompression(options.compression);
    }

    if (Boolean.TRUE.equals(options.saveRoi)) {
        ROIHandler.saveROIs(metadata.store);
    }

    writer.setMetadataRetrieve(metadata.store);
    writePlanes(
        writer,
        outputFiles,
        metadata,
        outputPixelType,
        sizeZ,
        sizeC,
        sizeT,
        options);
}

private PixelLayout determinePixelLayout() {
    int pixelType = FormatTools.UINT8;
    int samplesPerPixel = 1;

    switch (imp.getType()) {
        case ImagePlus.COLOR_RGB:
            samplesPerPixel = 3;
            break;
        case ImagePlus.GRAY16:
            pixelType = FormatTools.UINT16;
            break;
        case ImagePlus.GRAY32:
            pixelType = FormatTools.FLOAT;
            break;
        case ImagePlus.GRAY8:
        case ImagePlus.COLOR_256:
        default:
            break;
    }

    return new PixelLayout(pixelType, samplesPerPixel);
}

private MetadataContext createMetadata(PixelLayout layout) {
    OMEXMLService service;
    IMetadata store;

    try {
        ServiceFactory factory = new ServiceFactory();
        service = factory.getInstance(OMEXMLService.class);
        store = service.createOMEXMLMetadata(getOriginalXml());
    }
    catch (DependencyException | ServiceException e) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }

    if (store == null) {
        IJ.error("OME-XML Java library not found.");
        return null;
    }

    String xml = getOriginalXml();
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) store.getRoot();
    removeExistingRois(root, store);

    if (xml == null) {
        store.createRoot();
    }
    else if (store.getImageCount() > 1) {
        retainMatchingSeries(store, root, layout.pixelType);
    }

    return new MetadataContext(service, store);
}

private String getOriginalXml() {
    FileInfo fileInfo = imp.getOriginalFileInfo();
    if (fileInfo == null ||
        fileInfo.description == null ||
        fileInfo.description.indexOf("xml") < 0)
    {
        return null;
    }
    return fileInfo.description;
}

private void removeExistingRois(
    OMEXMLMetadataRoot root, IMetadata store)
{
    if (root == null) {
        return;
    }

    while (root.sizeOfROIList() > 0) {
        ROI roi = root.getROI(0);
        root.removeROI(roi);
    }
    store.setRoot(root);
}

private void retainMatchingSeries(
    IMetadata store, OMEXMLMetadataRoot root, int pixelType)
{
    int series = findMatchingSeries(store, pixelType, imp.getTitle());
    ome.xml.model.Image exportImage = root.getImage(series);

    List<ome.xml.model.Image> images = root.copyImageList();
    for (ome.xml.model.Image image : images) {
        if (!image.equals(exportImage)) {
            root.removeImage(image);
        }
    }
    store.setRoot(root);
}

private int findMatchingSeries(
    IMetadata store, int pixelType, String title)
{
    List<Integer> matches = new ArrayList<Integer>();

    for (int series = 0; series < store.getImageCount(); series++) {
        if (store.getPixelsType(series) == null) {
            continue;
        }

        int candidateType = FormatTools.pixelTypeFromString(
            store.getPixelsType(series).toString());
        String imageName = store.getImageName(series);

        if (candidateType == pixelType &&
            imageName != null &&
            title.indexOf(imageName) >= 0)
        {
            matches.add(series);
        }
    }

    if (matches.size() == 1) {
        return matches.get(0);
    }

    for (int candidate : matches) {
        if (isMostSpecificName(store, matches, candidate)) {
            return candidate;
        }
    }
    return 0;
}

private boolean isMostSpecificName(
    IMetadata store, List<Integer> matches, int candidate)
{
    String candidateName = store.getImageName(candidate);
    if (candidateName == null) {
        return false;
    }

    for (int other : matches) {
        if (other == candidate) {
            continue;
        }

        String otherName = store.getImageName(other);
        if (otherName != null && otherName.indexOf(candidateName) >= 0) {
            return false;
        }
    }
    return true;
}

private void configureMetadata(
    IFormatWriter writer,
    MetadataContext metadata,
    PixelLayout layout)
{
    IMetadata store = metadata.store;

    store.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    store.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    store.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    store.setPixelsSizeC(
        new PositiveInteger(layout.samplesPerPixel * imp.getNChannels()), 0);
    store.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);

    removeUnusedChannels(metadata);
    ensureMetadataIds(store);

    metadata.applyCalibrationFunction =
        configurePixelType(store, layout.pixelType);

    configureByteOrderAndDimensionOrder(store);
    metadata.luts = configureChannels(store, layout.samplesPerPixel);
    configureCalibration(store);
    correctDimensionMismatch(store);
    populateOriginalMetadata(writer, metadata);
    configureFrameRate(writer);
}

private void removeUnusedChannels(MetadataContext metadata) {
    try {
        metadata.service.removeChannels(
            metadata.service.getOMEMetadata(metadata.store),
            0,
            imp.getNChannels());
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

private boolean configurePixelType(IMetadata store, int pixelType) {
    try {
        int originalType = -1;
        if (store.getPixelsType(0) != null) {
            originalType = FormatTools.pixelTypeFromString(
                store.getPixelsType(0).toString());
        }

        boolean incompatibleType =
            pixelType != originalType &&
            (store.getPixelsType(0) == null ||
             !FormatTools.isSigned(originalType) ||
             FormatTools.getBytesPerPixel(originalType) !=
                 FormatTools.getBytesPerPixel(pixelType));

        if (incompatibleType) {
            store.setPixelsType(
                PixelType.fromString(
                    FormatTools.getPixelTypeString(pixelType)),
                0);
            return false;
        }

        return FormatTools.isSigned(originalType);
    }
    catch (EnumerationException e) {
        return false;
    }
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
            // Keep the metadata's existing dimension order.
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
                0,
                channel);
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

private void configureCalibration(IMetadata store) {
    Calibration calibration = imp.getCalibration();

    store.setPixelsPhysicalSizeX(
        FormatTools.getPhysicalSizeX(
            calibration.pixelWidth, calibration.getXUnit()),
        0);
    store.setPixelsPhysicalSizeY(
        FormatTools.getPhysicalSizeY(
            calibration.pixelHeight, calibration.getYUnit()),
        0);
    store.setPixelsPhysicalSizeZ(
        FormatTools.getPhysicalSizeZ(
            calibration.pixelDepth, calibration.getZUnit()),
        0);
    store.setPixelsTimeIncrement(
        FormatTools.getTime(
            Double.valueOf(calibration.frameInterval),
            calibration.getTimeUnit()),
        0);
}

private void correctDimensionMismatch(IMetadata store) {
    int actualPlanes = imp.getImageStackSize();
    int expectedPlanes =
        imp.getNChannels() * imp.getNSlices() * imp.getNFrames();

    if (actualPlanes == expectedPlanes) {
        return;
    }

    if (!Boolean.TRUE.equals(readWindowlessState())) {
        IJ.showMessageWithCancel(
            "Bio-Formats Exporter Warning",
            "The number of planes in the stack (" + actualPlanes +
            ") does not match the number of expected planes (" +
            expectedPlanes + ")." +
            "\nIf you select 'OK', only " + actualPlanes +
            " planes will be exported. If you wish to export all of the " +
            "planes,\nselect 'Cancel' and convert the Image5D window " +
            "to a stack.");
    }

    store.setPixelsSizeZ(new PositiveInteger(actualPlanes), 0);
    store.setPixelsSizeC(new PositiveInteger(1), 0);
    store.setPixelsSizeT(new PositiveInteger(1), 0);
}

private Boolean readWindowlessState() {
    return plugin.arg == null
        ? Boolean.FALSE
        : getBooleanMacroValue(plugin.arg, "windowless", Boolean.FALSE);
}

private void populateOriginalMetadata(
    IFormatWriter writer, MetadataContext metadata)
{
    Hashtable<String, Object> originalMetadata =
        new Hashtable<String, Object>();
    Object info = imp.getProperty("Info");

    if (info != null) {
        for (String line : info.toString().split("\n")) {
            int separator = line.lastIndexOf("=");
            if (separator <= 0) {
                continue;
            }

            String key = line.substring(0, separator).trim();
            String value = line.substring(separator + 1).trim();
            originalMetadata.put(key, value);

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

    try {
        metadata.service.populateOriginalMetadata(
            metadata.service.getOMEMetadata(metadata.store),
            originalMetadata);
    }
    catch (ServiceException e) {
        IJ.log("Could not populate original metadata");
        IJ.log(DebugTools.getStackTrace(e));
    }
}

private void configureFrameRate(IFormatWriter writer) {
    Calibration calibration = imp.getCalibration();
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
    String outfile,
    IMetadata store,
    int sizeZ,
    int sizeC,
    int sizeT,
    ExportOptions options)
{
    if (!isSplitEnabled(options)) {
        return new String[] { outfile };
    }

    int zFiles = Boolean.TRUE.equals(options.splitZ) ? sizeZ : 1;
    int cFiles = Boolean.TRUE.equals(options.splitC) ? sizeC : 1;
    int tFiles = Boolean.TRUE.equals(options.splitT) ? sizeT : 1;
    String[] outputFiles = new String[zFiles * cFiles * tFiles];

    int separator = outfile.lastIndexOf(File.separator);
    int dot = outfile.indexOf(".", separator + 1);
    if (dot < 0) {
        dot = outfile.length();
    }

    String base = outfile.substring(0, dot);
    String extension = outfile.substring(dot);
    String pattern = base +
        (Boolean.TRUE.equals(options.splitZ) ? "_Z%z" : "") +
        (Boolean.TRUE.equals(options.splitC) ? "_C%c" : "") +
        (Boolean.TRUE.equals(options.splitT) ? "_T%t" : "") +
        extension;

    int nextFile = 0;
    for (int t = 0; t < tFiles; t++) {
        for (int z = 0; z < zFiles; z++) {
            for (int c = 0; c < cFiles; c++) {
                int index = FormatTools.getIndex(
                    ORDER,
                    sizeZ,
                    sizeC,
                    sizeT,
                    sizeZ * sizeC * sizeT,
                    z,
                    c,
                    t);
                outputFiles[nextFile++] = FormatTools.getFilename(
                    0,
                    index,
                    store,
                    pattern,
                    Boolean.TRUE.equals(options.padded));
            }
        }
    }
    return outputFiles;
}

private boolean isSplitEnabled(ExportOptions options) {
    return Boolean.TRUE.equals(options.splitZ) ||
           Boolean.TRUE.equals(options.splitC) ||
           Boolean.TRUE.equals(options.splitT);
}

private void adjustMetadataForSplitFiles(
    IFormatWriter writer,
    IMetadata store,
    ExportOptions options)
{
    if (writer.getFormat().startsWith("OME")) {
        return;
    }

    if (Boolean.TRUE.equals(options.splitZ)) {
        store.setPixelsSizeZ(new PositiveInteger(1), 0);
    }
    if (Boolean.TRUE.equals(options.splitC)) {
        store.setPixelsSizeC(new PositiveInteger(1), 0);
    }
    if (Boolean.TRUE.equals(options.splitT)) {
        store.setPixelsSizeT(new PositiveInteger(1), 0);
    }
}

private int determineOutputPixelType(ImageProcessor processor) {
    Image image = processor.createImage();
    BufferedImage buffered = (BufferedImage) AWTImageTools.makeBuffered(
        image, processor.getColorModel());
    int pixelType = AWTImageTools.getPixelType(buffered);

    if (processor instanceof ColorProcessor) {
        return FormatTools.UINT8;
    }
    if (processor instanceof ShortProcessor) {
        return FormatTools.UINT16;
    }
    return pixelType;
}

private boolean configureCompression(
    IFormatWriter writer, ExportOptions options)
{
    String[] codecs = writer.getCompressionTypes();
    if (codecs == null || codecs.length <= 1) {
        return true;
    }

    if (contains(codecs, options.compression)) {
        return true;
    }

    if (Boolean.TRUE.equals(options.windowless)) {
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

private boolean prepareOutputFiles(
    String[] outputFiles, Boolean windowless)
{
    if (outputFiles.length <= 1 || !anyFileExists(outputFiles)) {
        return true;
    }

    if (Boolean.TRUE.equals(windowless)) {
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

private void writePlanes(
    IFormatWriter writer,
    String[] outputFiles,
    MetadataContext metadata,
    int outputPixelType,
    int sizeZ,
    int initialSizeC,
    int sizeT,
    ExportOptions options)
    throws FormatException, IOException
{
    ImageStack stack = imp.getImageStack();
    int size = imp.getImageStackSize();
    boolean writeStack = writer.canDoStacks() && size > 1;
    int start = writeStack ? 0 : imp.getCurrentSlice() - 1;
    int end = writeStack ? size : start + 1;
    boolean littleEndian = isLittleEndian(writer);

    writer.setInterleaved(false);

    int[] planeNumbers = new int[outputFiles.length];
    int sizeC = initialSizeC;

    for (int planeIndex = start; planeIndex < end; planeIndex++) {
        reportProgress(writeStack, planeIndex, size);

        ImageProcessor processor =
            unwrapProcessor(stack.getProcessor(planeIndex + 1));
        byte[] plane = createPlane(
            processor,
            metadata.applyCalibrationFunction,
            littleEndian);

        if (processor instanceof ColorProcessor && planeIndex == start) {
            sizeC /= 3;
        }

        int fileIndex = determineFileIndex(
            planeIndex,
            writeStack,
            size,
            sizeZ,
            sizeC,
            sizeT,
            options);

        writer.changeOutputFile(outputFiles[fileIndex]);

        int currentChannel = FormatTools.getZCTCoords(
            ORDER,
            sizeZ,
            sizeC,
            sizeT,
            imp.getStackSize(),
            planeIndex)[1];

        configureLookupTable(
            writer,
            processor,
            metadata.luts,
            currentChannel,
            outputPixelType,
            littleEndian,
            options.noLookupTables);

        writer.saveBytes(planeNumbers[fileIndex]++, plane);
    }
}

private void reportProgress(
    boolean writeStack, int planeIndex, int size)
{
    if (writeStack) {
        BF.status(false, "Saving plane " + (planeIndex + 1) + "/" + size);
        BF.progress(false, planeIndex, size);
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

private byte[] createPlane(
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

    byte[] plane = new byte[pixels.length];
    float[] calibration = processor.getCalibrationTable();
    for (int i = 0; i < pixels.length; i++) {
        plane[i] = (byte) calibration[pixels[i] & 0xff];
    }
    return plane;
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

    byte[] plane = new byte[pixels.length * 2];
    float[] calibration = processor.getCalibrationTable();
    for (int i = 0; i < pixels.length; i++) {
        short value = (short) calibration[pixels[i] & 0xffff];
        DataTools.unpackBytes(
            value, plane, i * 2, 2, littleEndian);
    }
    return plane;
}

private byte[] createColorPlane(ColorProcessor processor) {
    int pixelCount = processor.getWidth() * processor.getHeight();
    byte[][] channels = new byte[3][pixelCount];
    processor.getRGB(channels[0], channels[1], channels[2]);

    byte[] plane = new byte[3 * pixelCount];
    System.arraycopy(channels[0], 0, plane, 0, pixelCount);
    System.arraycopy(channels[1], 0, plane, pixelCount, pixelCount);
    System.arraycopy(channels[2], 0, plane, 2 * pixelCount, pixelCount);
    return plane;
}

private boolean isLittleEndian(IFormatWriter writer) {
    if (writer.getMetadataRetrieve().getPixelsBigEndian(0) != null) {
        return !writer.getMetadataRetrieve()
            .getPixelsBigEndian(0).booleanValue();
    }

    if (writer.getMetadataRetrieve().getPixelsBinDataCount(0) == 0) {
        return !writer.getMetadataRetrieve()
            .getPixelsBinDataBigEndian(0, 0).booleanValue();
    }

    return false;
}

private int determineFileIndex(
    int planeIndex,
    boolean writeStack,
    int planeCount,
    int sizeZ,
    int sizeC,
    int sizeT,
    ExportOptions options)
{
    if (!writeStack) {
        return 0;
    }

    int[] coordinates = FormatTools.getZCTCoords(
        ORDER, sizeZ, sizeC, sizeT, planeCount, planeIndex);

    int fileSizeZ = sizeZ;
    int fileSizeC = sizeC;
    int fileSizeT = sizeT;

    if (!Boolean.TRUE.equals(options.splitZ)) {
        coordinates[0] = 0;
        fileSizeZ = 1;
    }
    if (!Boolean.TRUE.equals(options.splitC)) {
        coordinates[1] = 0;
        fileSizeC = 1;
    }
    if (!Boolean.TRUE.equals(options.splitT)) {
        coordinates[2] = 0;
        fileSizeT = 1;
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

private void configureLookupTable(
    IFormatWriter writer,
    ImageProcessor processor,
    LUT[] luts,
    int currentChannel,
    int pixelType,
    boolean littleEndian,
    Boolean noLookupTables)
{
    if (processor.isDefaultLut() ||
        Boolean.TRUE.equals(noLookupTables))
    {
        return;
    }

    LUT lut = currentChannel >= 0 && currentChannel < luts.length
        ? luts[currentChannel]
        : null;

    if (lut == null) {
        writer.setColorModel(processor.getColorModel());
        return;
    }

    int bytesPerPixel = FormatTools.getBytesPerPixel(pixelType);
    if (bytesPerPixel == 1) {
        writer.setColorModel(lut);
    }
    else if (bytesPerPixel == 2) {
        writer.setColorModel(create16BitColorModel(lut, littleEndian));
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
                (sourceLut[channel][sourceIndex] * sourceSize) +
                (index % bins));
        }
    }

    return new Index16ColorModel(
        16, expanded[0].length, expanded, littleEndian);
}

private static final class ExportOptions {
    private String outfile;
    private Boolean splitZ;
    private Boolean splitC;
    private Boolean splitT;
    private Boolean padded;
    private Boolean saveRoi;
    private String compression;
    private Boolean noLookupTables;
    private Boolean windowless = Boolean.FALSE;
}

private static final class ExportTarget {
    private final String path;
    private final File file;

    private ExportTarget(String path, File file) {
        this.path = path;
        this.file = file;
    }
}

private static final class PixelLayout {
    private final int pixelType;
    private final int samplesPerPixel;

    private PixelLayout(int pixelType, int samplesPerPixel) {
        this.pixelType = pixelType;
        this.samplesPerPixel = samplesPerPixel;
    }
}

private static final class MetadataContext {
    private final OMEXMLService service;
    private final IMetadata store;
    private boolean applyCalibrationFunction;
    private LUT[] luts;

    private MetadataContext(OMEXMLService service, IMetadata store) {
        this.service = service;
        this.store = store;
    }
}