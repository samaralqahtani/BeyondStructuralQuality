public void run() {
    ExportOptions options = readExportOptions();
    String outfile = resolveOutputPath(options);

    if (isBlank(outfile)) {
        Macro.abort();
        return;
    }

    File outputFile = new File(outfile);
    options.applyWindowlessDefaults();

    if (!configureFileSplitting(options)) {
        return;
    }

    try (IFormatWriter writer = new ImageWriter().getWriter(outfile)) {
        exportImage(writer, outputFile, outfile, options);
    }
    catch (FormatException e) {
        WindowTools.reportException(e);
    }
    catch (IOException e) {
        WindowTools.reportException(e);
    }
}

private ExportOptions readExportOptions() {
    ExportOptions options = new ExportOptions();

    if (plugin.arg != null) {
        String arguments = plugin.arg;
        options.outfile = Macro.getValue(arguments, "outfile", null);
        options.splitZ = getBooleanArgument(arguments, "splitZ");
        options.splitC = getBooleanArgument(arguments, "splitC");
        options.splitT = getBooleanArgument(arguments, "splitT");
        options.padded = getBooleanArgument(arguments, "padded");
        options.saveRoi = getBooleanArgument(arguments, "saveRoi");
        options.compression = Macro.getValue(arguments, "compression", null);
        options.windowless = getBooleanArgument(arguments, "windowless", Boolean.FALSE);
        options.noLookupTables = getBooleanArgument(
                arguments, "skip_luts", Boolean.FALSE);

        selectImage(Macro.getValue(arguments, "imageid", null));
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

private Boolean getBooleanArgument(String arguments, String key) {
    String value = Macro.getValue(arguments, key, null);
    return value == null ? null : Boolean.valueOf(value);
}

private Boolean getBooleanArgument(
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
        // Use the current image.
    }
}

private String resolveOutputPath(ExportOptions options) {
    String outfile = options.outfile;

    if (options.isWindowless() && isBlank(outfile)) {
        outfile = createWindowlessOutputPath();
    }

    if (!isBlank(outfile)) {
        return outfile;
    }

    return chooseOutputPath();
}

private String createWindowlessOutputPath() {
    File temporaryFile = null;

    try {
        String baseName = removeExtension(imp.getTitle());
        String outputName = baseName + ".ome.tif";

        temporaryFile = File.createTempFile(baseName, ".ome.tif");
        File directory = temporaryFile.getParentFile();
        deleteFileWithName(directory, outputName);

        String outputPath = new File(directory, outputName).getAbsolutePath();
        if (Recorder.record) {
            Recorder.recordPath("outputfile", outputPath);
        }
        IJ.log("exporter outputfile " + outputPath);
        return outputPath;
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

private void deleteFileWithName(File directory, String name) {
    File[] files = directory == null ? null : directory.listFiles();
    if (files == null) {
        return;
    }

    for (File file : files) {
        if (name.equals(file.getName())) {
            file.delete();
            return;
        }
    }
}

private String chooseOutputPath() {
    JFileChooser chooser = GUITools.buildFileChooser(new ImageWriter(), false);
    chooser.setDialogTitle("Bio-Formats Exporter");

    String defaultDirectory = OpenDialog.getDefaultDirectory();
    if (defaultDirectory != null) {
        chooser.setCurrentDirectory(new File(defaultDirectory));
    }

    selectDefaultOutputFilter(chooser);

    if (chooser.showSaveDialog(IJ.getInstance()) !=
            JFileChooser.APPROVE_OPTION)
    {
        Macro.abort();
        return null;
    }

    File selectedFile = appendSelectedExtension(
            chooser.getSelectedFile(), chooser.getFileFilter());

    if (selectedFile.exists() && !confirmOverwrite(chooser, selectedFile)) {
        Macro.abort();
        return null;
    }

    File directory = selectedFile.getParentFile();
    if (directory == null) {
        directory = chooser.getCurrentDirectory();
    }

    String directoryPath = directory.getAbsolutePath() + File.separator;
    OpenDialog.setDefaultDirectory(directoryPath);

    if (Recorder.record) {
        Recorder.recordPath("save", selectedFile.getAbsolutePath());
    }

    return selectedFile.getAbsolutePath();
}

private void selectDefaultOutputFilter(JFileChooser chooser) {
    FileFilter[] filters = chooser.getChoosableFileFilters();
    ExtensionFileFilter fallback = null;

    for (FileFilter filter : filters) {
        if (!(filter instanceof ExtensionFileFilter)) {
            continue;
        }

        ExtensionFileFilter extensionFilter =
                (ExtensionFileFilter) filter;

        if (fallback == null) {
            fallback = extensionFilter;
        }
        if ("ome.tif".equals(extensionFilter.getExtension())) {
            chooser.setFileFilter(extensionFilter);
            return;
        }
    }

    if (fallback != null) {
        chooser.setFileFilter(fallback);
    }
}

private File appendSelectedExtension(File file, FileFilter filter) {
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

private boolean confirmOverwrite(JFileChooser chooser, File file) {
    int result = JOptionPane.showConfirmDialog(
            chooser,
            "The file " + file.getName() + " already exists. \n" +
                    "Would you like to replace it?",
            "Replace?",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE);

    return result == JOptionPane.OK_OPTION;
}

private boolean configureFileSplitting(ExportOptions options) {
    if (options.hasSplitConfiguration()) {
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
        IFormatWriter writer,
        File outputFile,
        String outfile,
        ExportOptions options)
        throws FormatException, IOException
{
    PixelDescription pixels = getPixelDescription();

    writer.setWriteSequentially(true);

    OMEXMLService service = createOMEXMLService();
    if (service == null) {
        IJ.error("OME-XML Java library not found.");
        return;
    }

    IMetadata metadata = createMetadata(service, pixels);
    if (metadata == null) {
        IJ.error("OME-XML Java library not found.");
        return;
    }

    ExportState state = configureMetadata(
            writer, service, metadata, pixels, options);

    String[] outputFiles = createOutputFiles(
            outfile, metadata, options, state);

    adjustMetadataForSplitFiles(writer, metadata, options);

    int writerPixelType = determineWriterPixelType();
    if (!writer.isSupportedType(writerPixelType)) {
        IJ.error("Pixel type (" +
                FormatTools.getPixelTypeString(writerPixelType) +
                ") not supported by this format.");
        return;
    }

    if (!configureCompression(writer, options)) {
        return;
    }

    if (!prepareExistingOutputFiles(outputFiles, options.isWindowless())) {
        return;
    }

    outputFile.delete();

    if (options.compression != null) {
        writer.setCompression(options.compression);
    }
    if (Boolean.TRUE.equals(options.saveRoi)) {
        ROIHandler.saveROIs(metadata);
    }

    writer.setMetadataRetrieve(metadata);
    writePlanes(
            writer,
            outputFiles,
            options,
            state,
            writerPixelType);

    writer.close();
}

private PixelDescription getPixelDescription() {
    PixelDescription description = new PixelDescription();
    description.channels = 1;

    switch (imp.getType()) {
        case ImagePlus.GRAY8:
        case ImagePlus.COLOR_256:
            description.pixelType = FormatTools.UINT8;
            break;
        case ImagePlus.COLOR_RGB:
            description.channels = 3;
            description.pixelType = FormatTools.UINT8;
            break;
        case ImagePlus.GRAY16:
            description.pixelType = FormatTools.UINT16;
            break;
        case ImagePlus.GRAY32:
            description.pixelType = FormatTools.FLOAT;
            break;
        default:
            throw new IllegalArgumentException(
                    "Unsupported ImagePlus type: " + imp.getType());
    }

    return description;
}

private OMEXMLService createOMEXMLService() {
    try {
        ServiceFactory factory = new ServiceFactory();
        return factory.getInstance(OMEXMLService.class);
    }
    catch (DependencyException ignored) {
        return null;
    }
    catch (ServiceException ignored) {
        return null;
    }
}

private IMetadata createMetadata(
        OMEXMLService service, PixelDescription pixels)
{
    String xml = getOriginalXml();

    try {
        IMetadata metadata = service.createOMEXMLMetadata(xml);
        removeExistingRois(metadata);

        if (xml == null) {
            metadata.createRoot();
        }
        else if (metadata.getImageCount() > 1) {
            retainMatchingSeries(metadata, pixels.pixelType);
        }

        return metadata;
    }
    catch (ServiceException e) {
        return null;
    }
}

private String getOriginalXml() {
    FileInfo fileInfo = imp.getOriginalFileInfo();
    if (fileInfo == null || fileInfo.description == null) {
        return null;
    }

    return fileInfo.description.indexOf("xml") < 0
            ? null
            : fileInfo.description;
}

private void removeExistingRois(IMetadata metadata) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) metadata.getRoot();

    while (root.sizeOfROIList() > 0) {
        root.removeROI(root.getROI(0));
    }

    metadata.setRoot(root);
}

private void retainMatchingSeries(IMetadata metadata, int pixelType) {
    OMEXMLMetadataRoot root =
            (OMEXMLMetadataRoot) metadata.getRoot();
    List<Integer> matchingSeries =
            findMatchingSeries(metadata, pixelType, imp.getTitle());
    int selectedSeries = chooseBestSeries(metadata, matchingSeries);

    ome.xml.model.Image exportImage = root.getImage(selectedSeries);
    List<ome.xml.model.Image> images = root.copyImageList();

    for (ome.xml.model.Image image : images) {
        if (!image.equals(exportImage)) {
            root.removeImage(image);
        }
    }

    metadata.setRoot(root);
}

private List<Integer> findMatchingSeries(
        IMetadata metadata, int pixelType, String title)
{
    List<Integer> matches = new ArrayList<Integer>();

    for (int series = 0; series < metadata.getImageCount(); series++) {
        if (metadata.getPixelsType(series) == null) {
            continue;
        }

        int seriesPixelType = FormatTools.pixelTypeFromString(
                metadata.getPixelsType(series).toString());
        String imageName = metadata.getImageName(series);

        if (seriesPixelType == pixelType &&
                imageName != null &&
                title.indexOf(imageName) >= 0)
        {
            matches.add(series);
        }
    }

    return matches;
}

private int chooseBestSeries(
        IMetadata metadata, List<Integer> matchingSeries)
{
    if (matchingSeries.size() == 1) {
        return matchingSeries.get(0);
    }
    if (matchingSeries.isEmpty()) {
        return 0;
    }

    for (Integer candidate : matchingSeries) {
        String candidateName = metadata.getImageName(candidate);
        boolean containedByAnotherName = false;

        for (Integer comparison : matchingSeries) {
            if (candidate.equals(comparison)) {
                continue;
            }

            String comparisonName = metadata.getImageName(comparison);
            if (candidateName != null &&
                    comparisonName != null &&
                    comparisonName.indexOf(candidateName) >= 0)
            {
                containedByAnotherName = true;
                break;
            }
        }

        if (!containedByAnotherName) {
            return candidate;
        }
    }

    return 0;
}

private ExportState configureMetadata(
        IFormatWriter writer,
        OMEXMLService service,
        IMetadata metadata,
        PixelDescription pixels,
        ExportOptions options)
{
    setImageDimensions(metadata, pixels.channels);
    removeExcessChannels(service, metadata);
    ensureMetadataIds(metadata);

    ExportState state = new ExportState();
    state.applyCalibrationFunction =
            configurePixelType(metadata, pixels.pixelType);

    ensureEndianAndDimensionOrder(metadata);
    state.luts = configureChannels(metadata, pixels.channels);
    configurePhysicalCalibration(metadata);

    normalizeIrregularStack(metadata, options.isWindowless());
    populateOriginalMetadata(writer, service, metadata);
    configureFrameRate(writer);

    state.sizeZ = metadata.getPixelsSizeZ(0).getValue();
    state.sizeC = metadata.getPixelsSizeC(0).getValue();
    state.sizeT = metadata.getPixelsSizeT(0).getValue();
    return state;
}

private void setImageDimensions(IMetadata metadata, int samplesPerPixel) {
    metadata.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    metadata.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    metadata.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    metadata.setPixelsSizeC(
            new PositiveInteger(samplesPerPixel * imp.getNChannels()), 0);
    metadata.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);
}

private void removeExcessChannels(
        OMEXMLService service, IMetadata metadata)
{
    try {
        service.removeChannels(
                service.getOMEMetadata(metadata),
                0,
                imp.getNChannels());
    }
    catch (ServiceException ignored) {
        // Existing metadata remains usable.
    }
}

private void ensureMetadataIds(IMetadata metadata) {
    if (metadata.getImageID(0) == null) {
        metadata.setImageID(MetadataTools.createLSID("Image", 0), 0);
    }
    if (metadata.getPixelsID(0) == null) {
        metadata.setPixelsID(MetadataTools.createLSID("Pixels", 0), 0);
    }
}

private boolean configurePixelType(IMetadata metadata, int pixelType) {
    try {
        int originalType = metadata.getPixelsType(0) == null
                ? -1
                : FormatTools.pixelTypeFromString(
                        metadata.getPixelsType(0).toString());

        boolean typeMustChange =
                pixelType != originalType &&
                (metadata.getPixelsType(0) == null ||
                 !FormatTools.isSigned(originalType) ||
                 FormatTools.getBytesPerPixel(originalType) !=
                         FormatTools.getBytesPerPixel(pixelType));

        if (typeMustChange) {
            metadata.setPixelsType(
                    PixelType.fromString(
                            FormatTools.getPixelTypeString(pixelType)),
                    0);
            return false;
        }

        return originalType >= 0 && FormatTools.isSigned(originalType);
    }
    catch (EnumerationException ignored) {
        return false;
    }
}

private void ensureEndianAndDimensionOrder(IMetadata metadata) {
    if (metadata.getPixelsBinDataCount(0) == 0 ||
            metadata.getPixelsBinDataBigEndian(0, 0) == null)
    {
        metadata.setPixelsBinDataBigEndian(Boolean.FALSE, 0, 0);
    }

    if (metadata.getPixelsDimensionOrder(0) == null) {
        try {
            metadata.setPixelsDimensionOrder(
                    DimensionOrder.fromString(ORDER), 0);
        }
        catch (EnumerationException ignored) {
            // Keep the existing dimension order.
        }
    }
}

private LUT[] configureChannels(
        IMetadata metadata, int samplesPerPixel)
{
    LUT[] luts = new LUT[imp.getNChannels()];

    for (int channel = 0; channel < imp.getNChannels(); channel++) {
        if (channel >= metadata.getChannelCount(0) ||
                metadata.getChannelID(0, channel) == null)
        {
            metadata.setChannelID(
                    MetadataTools.createLSID("Channel", 0, channel),
                    0,
                    channel);
        }

        metadata.setChannelSamplesPerPixel(
                new PositiveInteger(samplesPerPixel), 0, channel);

        if (imp instanceof CompositeImage) {
            luts[channel] =
                    ((CompositeImage) imp).getChannelLut(channel + 1);
        }
    }

    return luts;
}

private void configurePhysicalCalibration(IMetadata metadata) {
    Calibration calibration = imp.getCalibration();

    metadata.setPixelsPhysicalSizeX(
            FormatTools.getPhysicalSizeX(
                    calibration.pixelWidth, calibration.getXUnit()),
            0);
    metadata.setPixelsPhysicalSizeY(
            FormatTools.getPhysicalSizeY(
                    calibration.pixelHeight, calibration.getYUnit()),
            0);
    metadata.setPixelsPhysicalSizeZ(
            FormatTools.getPhysicalSizeZ(
                    calibration.pixelDepth, calibration.getZUnit()),
            0);
    metadata.setPixelsTimeIncrement(
            FormatTools.getTime(
                    Double.valueOf(calibration.frameInterval),
                    calibration.getTimeUnit()),
            0);
}

private void normalizeIrregularStack(
        IMetadata metadata, boolean windowless)
{
    int expectedPlanes =
            imp.getNChannels() * imp.getNSlices() * imp.getNFrames();
    int actualPlanes = imp.getImageStackSize();

    if (actualPlanes == expectedPlanes) {
        return;
    }

    if (!windowless) {
        IJ.showMessageWithCancel(
                "Bio-Formats Exporter Warning",
                "The number of planes in the stack (" + actualPlanes +
                ") does not match the number of expected planes (" +
                expectedPlanes + ")." +
                "\nIf you select 'OK', only " + actualPlanes +
                " planes will be exported. If you wish to export all of " +
                "the planes,\nselect 'Cancel' and convert the Image5D " +
                "window to a stack.");
    }

    metadata.setPixelsSizeZ(new PositiveInteger(actualPlanes), 0);
    metadata.setPixelsSizeC(new PositiveInteger(1), 0);
    metadata.setPixelsSizeT(new PositiveInteger(1), 0);
}

private void populateOriginalMetadata(
        IFormatWriter writer,
        OMEXMLService service,
        IMetadata metadata)
{
    Hashtable<String, Object> originalMetadata =
            new Hashtable<String, Object>();
    Object info = imp.getProperty("Info");

    if (info != null) {
        parseOriginalMetadata(writer, info.toString(), originalMetadata);
    }

    try {
        service.populateOriginalMetadata(
                service.getOMEMetadata(metadata), originalMetadata);
    }
    catch (ServiceException e) {
        IJ.log("Could not populate original metadata");
        IJ.log(DebugTools.getStackTrace(e));
    }
}

private void parseOriginalMetadata(
        IFormatWriter writer,
        String imageInfo,
        Hashtable<String, Object> metadata)
{
    for (String line : imageInfo.split("\n")) {
        int equals = line.lastIndexOf('=');
        if (equals <= 0) {
            continue;
        }

        String key = line.substring(0, equals).trim();
        String value = line.substring(equals + 1).trim();
        metadata.put(key, value);

        if (key.endsWith("BitsPerPixel")) {
            try {
                writer.setValidBitsPerPixel(Integer.parseInt(value));
            }
            catch (NumberFormatException ignored) {
                // Ignore malformed metadata.
            }
        }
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
        IMetadata metadata,
        ExportOptions options,
        ExportState state)
{
    if (!options.isSplit()) {
        return new String[] {outfile};
    }

    int fileCount =
            (options.isSplitZ() ? state.sizeZ : 1) *
            (options.isSplitC() ? state.sizeC : 1) *
            (options.isSplitT() ? state.sizeT : 1);

    String[] outputFiles = new String[fileCount];
    String[] pathParts = splitOutputPath(outfile);
    int nextFile = 0;

    for (int t = 0; t < (options.isSplitT() ? state.sizeT : 1); t++) {
        for (int z = 0; z < (options.isSplitZ() ? state.sizeZ : 1); z++) {
            for (int c = 0;
                    c < (options.isSplitC() ? state.sizeC : 1);
                    c++)
            {
                int index = FormatTools.getIndex(
                        ORDER,
                        state.sizeZ,
                        state.sizeC,
                        state.sizeT,
                        state.sizeZ * state.sizeC * state.sizeT,
                        z,
                        c,
                        t);

                String pattern =
                        pathParts[0] +
                        (options.isSplitZ() ? "_Z%z" : "") +
                        (options.isSplitC() ? "_C%c" : "") +
                        (options.isSplitT() ? "_T%t" : "") +
                        pathParts[1];

                outputFiles[nextFile++] = FormatTools.getFilename(
                        0,
                        index,
                        metadata,
                        pattern,
                        options.isPadded());
            }
        }
    }

    return outputFiles;
}

private String[] splitOutputPath(String outfile) {
    int separator = outfile.lastIndexOf(File.separator);
    int extension = outfile.indexOf('.', separator + 1);

    if (extension < 0) {
        return new String[] {outfile, ""};
    }

    return new String[] {
            outfile.substring(0, extension),
            outfile.substring(extension)
    };
}

private void adjustMetadataForSplitFiles(
        IFormatWriter writer,
        IMetadata metadata,
        ExportOptions options)
{
    if (writer.getFormat().startsWith("OME")) {
        return;
    }

    if (options.isSplitZ()) {
        metadata.setPixelsSizeZ(new PositiveInteger(1), 0);
    }
    if (options.isSplitC()) {
        metadata.setPixelsSizeC(new PositiveInteger(1), 0);
    }
    if (options.isSplitT()) {
        metadata.setPixelsSizeT(new PositiveInteger(1), 0);
    }
}

private int determineWriterPixelType() {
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

private boolean configureCompression(
        IFormatWriter writer, ExportOptions options)
{
    String[] codecs = writer.getCompressionTypes();
    if (codecs == null || codecs.length <= 1) {
        return true;
    }

    if (contains(codecs, options.compression) || options.isWindowless()) {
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

private boolean contains(String[] values, String target) {
    if (target == null) {
        return false;
    }

    for (String value : values) {
        if (target.equals(value)) {
            return true;
        }
    }
    return false;
}

private boolean prepareExistingOutputFiles(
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

private void writePlanes(
        IFormatWriter writer,
        String[] outputFiles,
        ExportOptions options,
        ExportState state,
        int writerPixelType)
        throws FormatException, IOException
{
    ImageStack stack = imp.getImageStack();
    int stackSize = imp.getImageStackSize();
    boolean writeStack = writer.canDoStacks() && stackSize > 1;
    int start = writeStack ? 0 : imp.getCurrentSlice() - 1;
    int end = writeStack ? stackSize : start + 1;
    boolean littleEndian = isLittleEndian(writer);

    writer.setInterleaved(false);

    int[] outputPlaneNumbers = new int[outputFiles.length];
    int effectiveSizeC = state.sizeC;

    for (int planeIndex = start; planeIndex < end; planeIndex++) {
        showSaveProgress(writeStack, planeIndex, stackSize);

        ImageProcessor processor = unwrapProcessor(
                stack.getProcessor(planeIndex + 1));
        byte[] plane = convertPlane(
                processor,
                littleEndian,
                state.applyCalibrationFunction);

        if (processor instanceof ColorProcessor && planeIndex == start) {
            effectiveSizeC /= 3;
        }

        int fileIndex = getOutputFileIndex(
                planeIndex,
                writeStack,
                stackSize,
                effectiveSizeC,
                state,
                options);

        writer.changeOutputFile(outputFiles[fileIndex]);

        int currentChannel = FormatTools.getZCTCoords(
                ORDER,
                state.sizeZ,
                effectiveSizeC,
                state.sizeT,
                imp.getStackSize(),
                planeIndex)[1];

        configureLookupTable(
                writer,
                processor,
                currentChannel,
                state.luts,
                writerPixelType,
                littleEndian,
                options);

        writer.saveBytes(outputPlaneNumbers[fileIndex]++, plane);
    }
}

private void showSaveProgress(
        boolean writeStack, int planeIndex, int stackSize)
{
    if (writeStack) {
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

private byte[] convertPlane(
        ImageProcessor processor,
        boolean littleEndian,
        boolean applyCalibration)
{
    if (processor instanceof ByteProcessor) {
        return convertBytePlane(processor, applyCalibration);
    }
    if (processor instanceof ShortProcessor) {
        return convertShortPlane(
                processor, littleEndian, applyCalibration);
    }
    if (processor instanceof FloatProcessor) {
        return DataTools.floatsToBytes(
                (float[]) processor.getPixels(), littleEndian);
    }
    if (processor instanceof ColorProcessor) {
        return convertColorPlane((ColorProcessor) processor);
    }

    throw new IllegalArgumentException(
            "Unsupported processor type: " +
                    processor.getClass().getName());
}

private byte[] convertBytePlane(
        ImageProcessor processor, boolean applyCalibration)
{
    byte[] pixels = (byte[]) processor.getPixels();
    if (!applyCalibration) {
        return pixels;
    }

    byte[] calibrated = new byte[pixels.length];
    float[] calibration = processor.getCalibrationTable();

    for (int i = 0; i < pixels.length; i++) {
        calibrated[i] = (byte) calibration[pixels[i] & 0xff];
    }
    return calibrated;
}

private byte[] convertShortPlane(
        ImageProcessor processor,
        boolean littleEndian,
        boolean applyCalibration)
{
    short[] pixels = (short[]) processor.getPixels();
    if (!applyCalibration) {
        return DataTools.shortsToBytes(pixels, littleEndian);
    }

    byte[] calibrated = new byte[pixels.length * 2];
    float[] calibration = processor.getCalibrationTable();

    for (int i = 0; i < pixels.length; i++) {
        short value =
                (short) calibration[pixels[i] & 0xffff];
        DataTools.unpackBytes(
                value, calibrated, i * 2, 2, littleEndian);
    }
    return calibrated;
}

private byte[] convertColorPlane(ColorProcessor processor) {
    int pixelCount = processor.getWidth() * processor.getHeight();
    byte[][] channels = new byte[3][pixelCount];
    processor.getRGB(channels[0], channels[1], channels[2]);

    byte[] plane = new byte[3 * pixelCount];
    System.arraycopy(channels[0], 0, plane, 0, pixelCount);
    System.arraycopy(channels[1], 0, plane, pixelCount, pixelCount);
    System.arraycopy(channels[2], 0, plane, 2 * pixelCount, pixelCount);
    return plane;
}

private int getOutputFileIndex(
        int planeIndex,
        boolean writeStack,
        int stackSize,
        int sizeC,
        ExportState state,
        ExportOptions options)
{
    if (!writeStack) {
        return 0;
    }

    int[] coordinates = FormatTools.getZCTCoords(
            ORDER,
            state.sizeZ,
            sizeC,
            state.sizeT,
            stackSize,
            planeIndex);

    int fileSizeZ = state.sizeZ;
    int fileSizeC = sizeC;
    int fileSizeT = state.sizeT;

    if (!options.isSplitZ()) {
        coordinates[0] = 0;
        fileSizeZ = 1;
    }
    if (!options.isSplitC()) {
        coordinates[1] = 0;
        fileSizeC = 1;
    }
    if (!options.isSplitT()) {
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

private boolean isLittleEndian(IFormatWriter writer) {
    if (writer.getMetadataRetrieve().getPixelsBigEndian(0) != null) {
        return !writer.getMetadataRetrieve()
                .getPixelsBigEndian(0).booleanValue();
    }

    if (writer.getMetadataRetrieve().getPixelsBinDataCount(0) == 0 &&
            writer.getMetadataRetrieve()
                    .getPixelsBinDataBigEndian(0, 0) != null)
    {
        return !writer.getMetadataRetrieve()
                .getPixelsBinDataBigEndian(0, 0).booleanValue();
    }

    return false;
}

private void configureLookupTable(
        IFormatWriter writer,
        ImageProcessor processor,
        int channel,
        LUT[] luts,
        int pixelType,
        boolean littleEndian,
        ExportOptions options)
{
    if (processor.isDefaultLut() ||
            Boolean.TRUE.equals(options.noLookupTables))
    {
        return;
    }

    LUT lut = channel >= 0 && channel < luts.length
            ? luts[channel]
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

private boolean isBlank(String value) {
    return value == null || value.length() == 0;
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

    private boolean isWindowless() {
        return Boolean.TRUE.equals(windowless);
    }

    private boolean isSplitZ() {
        return Boolean.TRUE.equals(splitZ);
    }

    private boolean isSplitC() {
        return Boolean.TRUE.equals(splitC);
    }

    private boolean isSplitT() {
        return Boolean.TRUE.equals(splitT);
    }

    private boolean isPadded() {
        return Boolean.TRUE.equals(padded);
    }

    private boolean isSplit() {
        return isSplitZ() || isSplitC() || isSplitT();
    }

    private boolean hasSplitConfiguration() {
        return splitZ != null && splitC != null && splitT != null;
    }

    private void applyWindowlessDefaults() {
        if (!isWindowless()) {
            return;
        }

        if (splitZ == null) splitZ = Boolean.FALSE;
        if (splitC == null) splitC = Boolean.FALSE;
        if (splitT == null) splitT = Boolean.FALSE;
        if (padded == null) padded = Boolean.FALSE;
        if (noLookupTables == null) noLookupTables = Boolean.FALSE;
    }
}

private static final class PixelDescription {
    private int pixelType;
    private int channels;
}

private static final class ExportState {
    private int sizeZ;
    private int sizeC;
    private int sizeT;
    private boolean applyCalibrationFunction;
    private LUT[] luts;
}