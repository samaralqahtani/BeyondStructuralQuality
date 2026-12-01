private static final class ExportOptions {
    private String outfile;
    private Boolean splitZ;
    private Boolean splitC;
    private Boolean splitT;
    private Boolean padded;
    private Boolean saveRoi;
    private String compression;
    private Boolean noLookupTables;
    private boolean windowless;
}

private static final class OutputSelection {
    private final String path;
    private final File file;

    private OutputSelection(String path, File file) {
        this.path = path;
        this.file = file;
    }
}

private static final class PixelInfo {
    private final int pixelType;
    private final int samplesPerPixel;

    private PixelInfo(int pixelType, int samplesPerPixel) {
        this.pixelType = pixelType;
        this.samplesPerPixel = samplesPerPixel;
    }
}

private static final class OutputPlan {
    private final String[] files;
    private final int sizeZ;
    private int sizeC;
    private final int sizeT;

    private OutputPlan(String[] files, int sizeZ, int sizeC, int sizeT) {
        this.files = files;
        this.sizeZ = sizeZ;
        this.sizeC = sizeC;
        this.sizeT = sizeT;
    }
}

public void run() {
    ExportOptions options = readOptions();
    resolveMacroOutput(options);

    if (options.windowless && isEmpty(options.outfile)) {
        options.outfile = createWindowlessOutput();
    }

    OutputSelection output = resolveOutput(options.outfile);
    if (output == null) {
        return;
    }
    options.outfile = output.path;

    applyWindowlessDefaults(options);
    if (!configureMultiFileOptions(options)) {
        return;
    }

    try (IFormatWriter writer = new ImageWriter().getWriter(options.outfile)) {
        export(writer, output.file, options);
    }
    catch (FormatException | IOException e) {
        WindowTools.reportException(e);
    }
}

private ExportOptions readOptions() {
    ExportOptions options = new ExportOptions();
    if (plugin.arg == null) {
        return options;
    }

    options.outfile = Macro.getValue(plugin.arg, "outfile", null);
    options.splitZ = readBooleanArgument(plugin.arg, "splitZ", null);
    options.splitC = readBooleanArgument(plugin.arg, "splitC", null);
    options.splitT = readBooleanArgument(plugin.arg, "splitT", null);
    options.padded = readBooleanArgument(plugin.arg, "padded", null);
    options.saveRoi = readBooleanArgument(plugin.arg, "saveRoi", null);
    options.compression = Macro.getValue(plugin.arg, "compression", null);
    options.windowless = Boolean.TRUE.equals(
        readBooleanArgument(plugin.arg, "windowless", Boolean.FALSE));
    options.noLookupTables = readBooleanArgument(
        plugin.arg, "skip_luts", Boolean.FALSE);

    selectImage(Macro.getValue(plugin.arg, "imageid", null));
    plugin.arg = null;
    return options;
}

private Boolean readBooleanArgument(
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
    catch (RuntimeException ignored) {
        // Use the current ImagePlus.
    }
}

private void resolveMacroOutput(ExportOptions options) {
    if (options.outfile != null) {
        return;
    }

    String macroOptions = Macro.getOptions();
    if (macroOptions != null) {
        options.outfile = Macro.getValue(macroOptions, "save", null);
    }
}

private String createWindowlessOutput() {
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
    File[] files = directory.listFiles();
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

private OutputSelection resolveOutput(String outfile) {
    if (!isEmpty(outfile)) {
        return new OutputSelection(outfile, new File(outfile));
    }
    return promptForOutput();
}

private OutputSelection promptForOutput() {
    JFileChooser chooser = createOutputChooser();
    if (chooser.showSaveDialog(IJ.getInstance()) != JFileChooser.APPROVE_OPTION) {
        Macro.abort();
        return null;
    }

    File selectedFile = chooser.getSelectedFile();
    String directory = chooser.getCurrentDirectory().getPath() + File.separator;
    String name = chooser.getName(selectedFile);

    if (selectedFile.exists()) {
        if (!confirmReplacement(chooser, selectedFile)) {
            Macro.abort();
            return null;
        }
    }
    else {
        FileWithName adjusted = applySelectedExtension(chooser, selectedFile, name);
        selectedFile = adjusted.file;
        name = adjusted.name;

        if (selectedFile.exists() && !confirmReplacement(chooser, selectedFile)) {
            Macro.abort();
            return null;
        }
    }

    OpenDialog.setDefaultDirectory(directory);
    if (Recorder.record) {
        Recorder.recordPath("save", directory + name);
    }

    return new OutputSelection(
        new File(directory, name).getAbsolutePath(), selectedFile);
}

private JFileChooser createOutputChooser() {
    JFileChooser chooser = GUITools.buildFileChooser(new ImageWriter(), false);
    chooser.setDialogTitle("Bio-Formats Exporter");

    String defaultDirectory = OpenDialog.getDefaultDirectory();
    if (defaultDirectory != null) {
        chooser.setCurrentDirectory(new File(defaultDirectory));
    }

    FileFilter defaultFilter = findDefaultOutputFilter(
        chooser.getChoosableFileFilters());
    if (defaultFilter != null) {
        chooser.setFileFilter(defaultFilter);
    }
    return chooser;
}

private FileFilter findDefaultOutputFilter(FileFilter[] filters) {
    ExtensionFileFilter firstExtensionFilter = null;
    for (FileFilter filter : filters) {
        if (!(filter instanceof ExtensionFileFilter)) {
            continue;
        }

        ExtensionFileFilter extensionFilter = (ExtensionFileFilter) filter;
        if (firstExtensionFilter == null) {
            firstExtensionFilter = extensionFilter;
        }
        if ("ome.tif".equals(extensionFilter.getExtension())) {
            return extensionFilter;
        }
    }
    return firstExtensionFilter;
}

private static final class FileWithName {
    private final File file;
    private final String name;

    private FileWithName(File file, String name) {
        this.file = file;
        this.name = name;
    }
}

private FileWithName applySelectedExtension(
    JFileChooser chooser, File selectedFile, String name)
{
    FileFilter filter = chooser.getFileFilter();
    if (!(filter instanceof ExtensionFileFilter)) {
        return new FileWithName(selectedFile, name);
    }

    String[] extensions = ((ExtensionFileFilter) filter).getExtensions();
    if (extensions.length == 0) {
        return new FileWithName(selectedFile, name);
    }

    if (!hasExtension(name, extensions)) {
        name += "." + extensions[0];
    }

    String path = selectedFile.getAbsolutePath();
    if (!path.toLowerCase().endsWith("." + extensions[0].toLowerCase())) {
        selectedFile = new File(path + "." + extensions[0]);
    }
    return new FileWithName(selectedFile, name);
}

private boolean hasExtension(String name, String[] extensions) {
    String lowerName = name.toLowerCase();
    for (String extension : extensions) {
        if (lowerName.endsWith("." + extension.toLowerCase())) {
            return true;
        }
    }
    return false;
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

private void applyWindowlessDefaults(ExportOptions options) {
    if (!options.windowless) {
        return;
    }

    options.splitZ = defaultBoolean(options.splitZ, false);
    options.splitC = defaultBoolean(options.splitC, false);
    options.splitT = defaultBoolean(options.splitT, false);
    options.padded = defaultBoolean(options.padded, false);
    options.noLookupTables = defaultBoolean(options.noLookupTables, false);
}

private Boolean defaultBoolean(Boolean value, boolean defaultValue) {
    return value == null ? Boolean.valueOf(defaultValue) : value;
}

private boolean configureMultiFileOptions(ExportOptions options) {
    if (options.splitZ != null &&
        options.splitC != null &&
        options.splitT != null)
    {
        options.padded = defaultBoolean(options.padded, false);
        return true;
    }

    GenericDialog dialog =
        new GenericDialog("Bio-Formats Exporter - Multiple Files");
    dialog.addCheckbox("Write_each_Z_section to a separate file", false);
    dialog.addCheckbox("Write_each_timepoint to a separate file", false);
    dialog.addCheckbox("Write_each_channel to a separate file", false);
    dialog.addCheckbox("Use zero padding for filename indexes", false);
    dialog.addCheckbox("Do_not_save_lookup_tables", false);

    Vector<?> checkboxes = dialog.getCheckboxes();
    ((Checkbox) checkboxes.get(checkboxes.size() - 1)).setVisible(false);

    dialog.showDialog();
    options.splitZ = dialog.getNextBoolean();
    options.splitT = dialog.getNextBoolean();
    options.splitC = dialog.getNextBoolean();
    options.padded = dialog.getNextBoolean();
    options.noLookupTables = dialog.getNextBoolean();
    return !dialog.wasCanceled();
}

private void export(
    IFormatWriter writer, File selectedFile, ExportOptions options)
    throws FormatException, IOException
{
    PixelInfo pixelInfo = getPixelInfo();
    writer.setWriteSequentially(true);

    OMEXMLService service = createOMEXMLService();
    if (service == null) {
        IJ.error("OME-XML Java library not found.");
        return;
    }

    String xml = getOriginalXml();
    IMetadata metadata = createMetadata(service, xml);
    if (metadata == null) {
        IJ.error("OME-XML Java library not found.");
        return;
    }

    boolean applyCalibration = configureMetadata(
        writer, service, metadata, xml, pixelInfo);

    OutputPlan outputPlan = createOutputPlan(metadata, options);
    adjustMetadataForSplitFiles(writer, metadata, options);

    int writerPixelType = getWriterPixelType();
    if (!writer.isSupportedType(writerPixelType)) {
        IJ.error("Pixel type (" +
            FormatTools.getPixelTypeString(writerPixelType) +
            ") not supported by this format.");
        return;
    }

    if (!configureCompressionAndRois(writer, options)) {
        return;
    }
    if (!prepareOutputFiles(outputPlan.files, options.windowless)) {
        return;
    }

    if (selectedFile != null) {
        selectedFile.delete();
    }
    if (options.compression != null) {
        writer.setCompression(options.compression);
    }
    if (Boolean.TRUE.equals(options.saveRoi)) {
        ROIHandler.saveROIs(metadata);
    }

    writer.setMetadataRetrieve(metadata);
    writePlanes(
        writer, metadata, outputPlan, options, writerPixelType,
        applyCalibration);
}

private PixelInfo getPixelInfo() {
    switch (imp.getType()) {
        case ImagePlus.GRAY8:
        case ImagePlus.COLOR_256:
            return new PixelInfo(FormatTools.UINT8, 1);
        case ImagePlus.COLOR_RGB:
            return new PixelInfo(FormatTools.UINT8, 3);
        case ImagePlus.GRAY16:
            return new PixelInfo(FormatTools.UINT16, 1);
        case ImagePlus.GRAY32:
            return new PixelInfo(FormatTools.FLOAT, 1);
        default:
            return new PixelInfo(FormatTools.UINT8, 1);
    }
}

private OMEXMLService createOMEXMLService() {
    try {
        return new ServiceFactory().getInstance(OMEXMLService.class);
    }
    catch (DependencyException | ServiceException ignored) {
        return null;
    }
}

private String getOriginalXml() {
    FileInfo fileInfo = imp.getOriginalFileInfo();
    if (fileInfo == null ||
        fileInfo.description == null ||
        !fileInfo.description.contains("xml"))
    {
        return null;
    }
    return fileInfo.description;
}

private IMetadata createMetadata(OMEXMLService service, String xml) {
    try {
        return service.createOMEXMLMetadata(xml);
    }
    catch (ServiceException ignored) {
        return null;
    }
}

private boolean configureMetadata(
    IFormatWriter writer,
    OMEXMLService service,
    IMetadata metadata,
    String xml,
    PixelInfo pixelInfo)
{
    removeExistingRois(metadata);
    selectExportedSeries(metadata, xml, pixelInfo.pixelType);

    metadata.setPixelsSizeX(new PositiveInteger(imp.getWidth()), 0);
    metadata.setPixelsSizeY(new PositiveInteger(imp.getHeight()), 0);
    metadata.setPixelsSizeZ(new PositiveInteger(imp.getNSlices()), 0);
    metadata.setPixelsSizeC(new PositiveInteger(
        pixelInfo.samplesPerPixel * imp.getNChannels()), 0);
    metadata.setPixelsSizeT(new PositiveInteger(imp.getNFrames()), 0);

    removeExtraChannels(service, metadata);
    ensureMetadataIds(metadata);

    boolean applyCalibration = configurePixelType(
        metadata, pixelInfo.pixelType);
    configureDimensionMetadata(metadata);
    configureChannels(metadata, pixelInfo.samplesPerPixel);
    configureCalibration(metadata);
    correctStackDimensions(metadata);
    populateOriginalMetadata(writer, service, metadata);
    configureFrameRate(writer);

    return applyCalibration;
}

private void removeExistingRois(IMetadata metadata) {
    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) metadata.getRoot();
    while (root.sizeOfROIList() > 0) {
        ROI roi = root.getROI(0);
        root.removeROI(roi);
    }
    metadata.setRoot(root);
}

private void selectExportedSeries(
    IMetadata metadata, String xml, int pixelType)
{
    if (xml == null) {
        metadata.createRoot();
        return;
    }
    if (metadata.getImageCount() <= 1) {
        return;
    }

    List<Integer> matches = findMatchingSeries(metadata, pixelType);
    int series = selectBestSeries(metadata, matches);

    OMEXMLMetadataRoot root = (OMEXMLMetadataRoot) metadata.getRoot();
    ome.xml.model.Image exportImage = root.getImage(series);
    for (ome.xml.model.Image image : root.copyImageList()) {
        if (!image.equals(exportImage)) {
            root.removeImage(image);
        }
    }
    metadata.setRoot(root);
}

private List<Integer> findMatchingSeries(
    IMetadata metadata, int pixelType)
{
    List<Integer> matches = new ArrayList<Integer>();
    String title = imp.getTitle();

    for (int series = 0; series < metadata.getImageCount(); series++) {
        if (metadata.getPixelsType(series) == null) {
            continue;
        }

        int candidateType = FormatTools.pixelTypeFromString(
            metadata.getPixelsType(series).toString());
        String imageName = metadata.getImageName(series);
        if (candidateType == pixelType &&
            imageName != null &&
            title.contains(imageName))
        {
            matches.add(series);
        }
    }
    return matches;
}

private int selectBestSeries(
    IMetadata metadata, List<Integer> matches)
{
    if (matches.size() == 1) {
        return matches.get(0);
    }
    if (matches.size() < 2) {
        return 0;
    }

    for (int candidate : matches) {
        String candidateName = metadata.getImageName(candidate);
        boolean containedByAnotherName = false;

        for (int other : matches) {
            if (candidate == other) {
                continue;
            }

            String otherName = metadata.getImageName(other);
            if (otherName != null &&
                candidateName != null &&
                otherName.contains(candidateName))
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

private void removeExtraChannels(
    OMEXMLService service, IMetadata metadata)
{
    try {
        service.removeChannels(
            service.getOMEMetadata(metadata), 0, imp.getNChannels());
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

private boolean configurePixelType(
    IMetadata metadata, int pixelType)
{
    try {
        int originalType = metadata.getPixelsType(0) == null
            ? -1
            : FormatTools.pixelTypeFromString(
                metadata.getPixelsType(0).toString());

        boolean typeChanged = pixelType != originalType;
        boolean compatibleSignedType =
            metadata.getPixelsType(0) != null &&
            FormatTools.isSigned(originalType) &&
            FormatTools.getBytesPerPixel(originalType) ==
                FormatTools.getBytesPerPixel(pixelType);

        if (typeChanged && !compatibleSignedType) {
            metadata.setPixelsType(PixelType.fromString(
                FormatTools.getPixelTypeString(pixelType)), 0);
            return false;
        }
        return FormatTools.isSigned(originalType);
    }
    catch (EnumerationException ignored) {
        return false;
    }
}

private void configureDimensionMetadata(IMetadata metadata) {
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
            // Leave the existing dimension order unchanged.
        }
    }
}

private void configureChannels(
    IMetadata metadata, int samplesPerPixel)
{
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
    }
}

private void configureCalibration(IMetadata metadata) {
    Calibration calibration = imp.getCalibration();
    metadata.setPixelsPhysicalSizeX(
        FormatTools.getPhysicalSizeX(
            calibration.pixelWidth, calibration.getXUnit()), 0);
    metadata.setPixelsPhysicalSizeY(
        FormatTools.getPhysicalSizeY(
            calibration.pixelHeight, calibration.getYUnit()), 0);
    metadata.setPixelsPhysicalSizeZ(
        FormatTools.getPhysicalSizeZ(
            calibration.pixelDepth, calibration.getZUnit()), 0);
    metadata.setPixelsTimeIncrement(
        FormatTools.getTime(
            Double.valueOf(calibration.frameInterval),
            calibration.getTimeUnit()), 0);
}

private void correctStackDimensions(IMetadata metadata) {
    int expectedPlanes =
        imp.getNChannels() * imp.getNSlices() * imp.getNFrames();
    if (imp.getImageStackSize() == expectedPlanes) {
        return;
    }

    ExportOptions options = null;
    if (!isWindowlessInvocation()) {
        IJ.showMessageWithCancel(
            "Bio-Formats Exporter Warning",
            "The number of planes in the stack (" +
                imp.getImageStackSize() +
                ") does not match the number of expected planes (" +
                expectedPlanes + ")." +
                "\nIf you select 'OK', only " +
                imp.getImageStackSize() +
                " planes will be exported. If you wish to export all of the " +
                "planes,\nselect 'Cancel' and convert the Image5D window " +
                "to a stack.");
    }

    metadata.setPixelsSizeZ(
        new PositiveInteger(imp.getImageStackSize()), 0);
    metadata.setPixelsSizeC(new PositiveInteger(1), 0);
    metadata.setPixelsSizeT(new PositiveInteger(1), 0);
}

private boolean isWindowlessInvocation() {
    String options = Macro.getOptions();
    return options != null &&
        Boolean.valueOf(Macro.getValue(options, "windowless", "false"));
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
        for (String line : info.toString().split("\n")) {
            int separator = line.lastIndexOf('=');
            if (separator <= 0) {
                continue;
            }

            String key = line.substring(0, separator).trim();
            String value = line.substring(separator + 1).trim();
            originalMetadata.put(key, value);

            if (key.endsWith("BitsPerPixel")) {
                writer.setValidBitsPerPixel(Integer.parseInt(value));
            }
        }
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

private OutputPlan createOutputPlan(
    IMetadata metadata, ExportOptions options)
{
    int sizeZ = metadata.getPixelsSizeZ(0).getValue();
    int sizeC = metadata.getPixelsSizeC(0).getValue();
    int sizeT = metadata.getPixelsSizeT(0).getValue();

    if (!Boolean.TRUE.equals(options.splitZ) &&
        !Boolean.TRUE.equals(options.splitC) &&
        !Boolean.TRUE.equals(options.splitT))
    {
        return new OutputPlan(
            new String[] {options.outfile}, sizeZ, sizeC, sizeT);
    }

    int fileCount =
        (Boolean.TRUE.equals(options.splitZ) ? sizeZ : 1) *
        (Boolean.TRUE.equals(options.splitC) ? sizeC : 1) *
        (Boolean.TRUE.equals(options.splitT) ? sizeT : 1);

    String[] files = new String[fileCount];
    String[] pathParts = splitPathAtExtension(options.outfile);
    int nextFile = 0;

    for (int t = 0;
        t < (Boolean.TRUE.equals(options.splitT) ? sizeT : 1);
        t++)
    {
        for (int z = 0;
            z < (Boolean.TRUE.equals(options.splitZ) ? sizeZ : 1);
            z++)
        {
            for (int c = 0;
                c < (Boolean.TRUE.equals(options.splitC) ? sizeC : 1);
                c++)
            {
                int index = FormatTools.getIndex(
                    ORDER, sizeZ, sizeC, sizeT, sizeZ * sizeC * sizeT,
                    z, c, t);
                String pattern = pathParts[0] +
                    (Boolean.TRUE.equals(options.splitZ) ? "_Z%z" : "") +
                    (Boolean.TRUE.equals(options.splitC) ? "_C%c" : "") +
                    (Boolean.TRUE.equals(options.splitT) ? "_T%t" : "") +
                    pathParts[1];

                files[nextFile++] = FormatTools.getFilename(
                    0, index, metadata, pattern,
                    Boolean.TRUE.equals(options.padded));
            }
        }
    }

    return new OutputPlan(files, sizeZ, sizeC, sizeT);
}

private String[] splitPathAtExtension(String path) {
    int separator = path.lastIndexOf(File.separator);
    int extension = path.indexOf('.', separator + 1);
    if (extension < 0) {
        return new String[] {path, ""};
    }
    return new String[] {
        path.substring(0, extension),
        path.substring(extension)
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

    if (Boolean.TRUE.equals(options.splitZ)) {
        metadata.setPixelsSizeZ(new PositiveInteger(1), 0);
    }
    if (Boolean.TRUE.equals(options.splitC)) {
        metadata.setPixelsSizeC(new PositiveInteger(1), 0);
    }
    if (Boolean.TRUE.equals(options.splitT)) {
        metadata.setPixelsSizeT(new PositiveInteger(1), 0);
    }
}

private int getWriterPixelType() {
    ImageProcessor processor = imp.getImageStack().getProcessor(1);
    Image image = processor.createImage();
    BufferedImage buffered = AWTImageTools.makeBuffered(
        image, processor.getColorModel());

    if (processor instanceof ColorProcessor) {
        return FormatTools.UINT8;
    }
    if (processor instanceof ShortProcessor) {
        return FormatTools.UINT16;
    }
    return AWTImageTools.getPixelType(buffered);
}

private boolean configureCompressionAndRois(
    IFormatWriter writer, ExportOptions options)
{
    String[] codecs = writer.getCompressionTypes();
    if (codecs == null || codecs.length <= 1) {
        return true;
    }

    boolean validCompression = false;
    if (options.compression != null) {
        for (String codec : codecs) {
            if (codec.equals(options.compression)) {
                validCompression = true;
                break;
            }
        }
    }

    if (validCompression || options.windowless) {
        return true;
    }

    GenericDialog dialog =
        new GenericDialog("Bio-Formats Exporter Options");
    dialog.addChoice("Compression type: ", codecs, codecs[0]);
    dialog.addCheckbox(
        "Export ROIs",
        options.saveRoi == null || options.saveRoi.booleanValue());
    dialog.showDialog();

    options.saveRoi = dialog.getNextBoolean();
    if (dialog.wasCanceled()) {
        return false;
    }

    options.compression = dialog.getNextChoice();
    return true;
}

private boolean prepareOutputFiles(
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
    IMetadata metadata,
    OutputPlan outputPlan,
    ExportOptions options,
    int writerPixelType,
    boolean applyCalibration)
    throws FormatException, IOException
{
    ImageStack stack = imp.getImageStack();
    int stackSize = imp.getImageStackSize();
    boolean writeStack = writer.canDoStacks() && stackSize > 1;
    int start = writeStack ? 0 : imp.getCurrentSlice() - 1;
    int end = writeStack ? stackSize : start + 1;
    boolean littleEndian = isLittleEndian(writer);
    LUT[] luts = getChannelLuts();

    writer.setInterleaved(false);
    int[] planeNumbers = new int[outputPlan.files.length];

    for (int index = start; index < end; index++) {
        updateProgress(writeStack, index, stackSize);

        ImageProcessor processor = unwrapProcessor(
            stack.getProcessor(index + 1));
        byte[] plane = createPlane(
            processor, littleEndian, applyCalibration);

        if (processor instanceof ColorProcessor && index == start) {
            outputPlan.sizeC /= 3;
        }

        int fileIndex = getOutputFileIndex(
            index, stackSize, writeStack, outputPlan, options);
        writer.changeOutputFile(outputPlan.files[fileIndex]);

        applyLookupTable(
            writer, processor, luts, index, stackSize,
            outputPlan, options, writerPixelType, littleEndian);

        writer.saveBytes(planeNumbers[fileIndex]++, plane);
    }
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

private LUT[] getChannelLuts() {
    LUT[] luts = new LUT[imp.getNChannels()];
    if (!(imp instanceof CompositeImage)) {
        return luts;
    }

    CompositeImage composite = (CompositeImage) imp;
    for (int channel = 0; channel < luts.length; channel++) {
        luts[channel] = composite.getChannelLut(channel + 1);
    }
    return luts;
}

private void updateProgress(
    boolean writeStack, int index, int stackSize)
{
    if (writeStack) {
        BF.status(false, "Saving plane " + (index + 1) + "/" + stackSize);
        BF.progress(false, index, stackSize);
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
    boolean littleEndian,
    boolean applyCalibration)
{
    if (processor instanceof ByteProcessor) {
        return createBytePlane(processor, applyCalibration);
    }
    if (processor instanceof ShortProcessor) {
        return createShortPlane(processor, littleEndian, applyCalibration);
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
    for (int pixel = 0; pixel < pixels.length; pixel++) {
        plane[pixel] =
            (byte) calibration[pixels[pixel] & 0xff];
    }
    return plane;
}

private byte[] createShortPlane(
    ImageProcessor processor,
    boolean littleEndian,
    boolean applyCalibration)
{
    short[] pixels = (short[]) processor.getPixels();
    if (!applyCalibration) {
        return DataTools.shortsToBytes(pixels, littleEndian);
    }

    byte[] plane = new byte[pixels.length * 2];
    float[] calibration = processor.getCalibrationTable();
    for (int pixel = 0; pixel < pixels.length; pixel++) {
        short value =
            (short) calibration[pixels[pixel] & 0xffff];
        DataTools.unpackBytes(
            value, plane, pixel * 2, 2, littleEndian);
    }
    return plane;
}

private byte[] createColorPlane(ColorProcessor processor) {
    int planeSize = processor.getWidth() * processor.getHeight();
    byte[][] channels = new byte[3][planeSize];
    processor.getRGB(channels[0], channels[1], channels[2]);

    byte[] plane = new byte[3 * planeSize];
    System.arraycopy(channels[0], 0, plane, 0, planeSize);
    System.arraycopy(channels[1], 0, plane, planeSize, planeSize);
    System.arraycopy(channels[2], 0, plane, 2 * planeSize, planeSize);
    return plane;
}

private int getOutputFileIndex(
    int plane,
    int stackSize,
    boolean writeStack,
    OutputPlan plan,
    ExportOptions options)
{
    if (!writeStack) {
        return 0;
    }

    int[] coordinates = FormatTools.getZCTCoords(
        ORDER, plan.sizeZ, plan.sizeC, plan.sizeT, stackSize, plane);

    int fileZ = Boolean.TRUE.equals(options.splitZ) ? plan.sizeZ : 1;
    int fileC = Boolean.TRUE.equals(options.splitC) ? plan.sizeC : 1;
    int fileT = Boolean.TRUE.equals(options.splitT) ? plan.sizeT : 1;

    if (!Boolean.TRUE.equals(options.splitZ)) {
        coordinates[0] = 0;
    }
    if (!Boolean.TRUE.equals(options.splitC)) {
        coordinates[1] = 0;
    }
    if (!Boolean.TRUE.equals(options.splitT)) {
        coordinates[2] = 0;
    }

    return FormatTools.getIndex(
        ORDER, fileZ, fileC, fileT, fileZ * fileC * fileT,
        coordinates[0], coordinates[1], coordinates[2]);
}

private void applyLookupTable(
    IFormatWriter writer,
    ImageProcessor processor,
    LUT[] luts,
    int plane,
    int stackSize,
    OutputPlan plan,
    ExportOptions options,
    int pixelType,
    boolean littleEndian)
{
    if (processor.isDefaultLut() ||
        Boolean.TRUE.equals(options.noLookupTables))
    {
        return;
    }

    int channel = FormatTools.getZCTCoords(
        ORDER, plan.sizeZ, plan.sizeC, plan.sizeT, stackSize, plane)[1];

    if (channel >= luts.length || luts[channel] == null) {
        writer.setColorModel(processor.getColorModel());
        return;
    }

    if (FormatTools.getBytesPerPixel(pixelType) == 1) {
        writer.setColorModel(luts[channel]);
    }
    else if (FormatTools.getBytesPerPixel(pixelType) == 2) {
        writer.setColorModel(
            create16BitColorModel(luts[channel], littleEndian));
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

private boolean isEmpty(String value) {
    return value == null || value.length() == 0;
}