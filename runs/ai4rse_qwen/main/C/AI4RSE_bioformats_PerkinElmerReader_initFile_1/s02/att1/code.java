protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    LOGGER.info("Finding HTML companion file");
    String htmlId = findHtmlCompanionFile(id);
    super.initFile(htmlId);

    initializeFileLists();
    findMetadataFiles(htmlId);
    
    LOGGER.info("Parsing metadata values");
    parseMetadataFiles();
    
    LOGGER.info("Populating metadata");
    populateCoreMetadata();
    populateMetadataStore();
}

private String findHtmlCompanionFile(String id) throws FormatException, IOException {
    if (checkSuffix(id, HTM_SUFFIX)) {
        return id;
    }
    
    Location parent = new Location(id).getAbsoluteFile().getParentFile();
    String[] ls = parent.list();
    for (String file : ls) {
        if (checkSuffix(file, HTM_SUFFIX) && !file.startsWith(".")) {
            return new Location(parent.getAbsolutePath(), file).getAbsolutePath();
        }
    }
    return id;
}

private void initializeFileLists() {
    allFiles = new ArrayList<String>();
    files = new PixelsFile[0];
}

private void findMetadataFiles(String id) throws IOException {
    Location tmpFile = new Location(id).getAbsoluteFile();
    Location workingDir = tmpFile.getParentFile();
    if (workingDir == null) workingDir = new Location(".");
    String workingDirPath = workingDir.getPath();
    if (!workingDirPath.equals("")) workingDirPath += File.separator;
    String[] ls = workingDir.list(true);
    if (!new Location(id).exists()) {
        ls = Location.getIdMap().keySet().toArray(new String[0]);
        workingDirPath = "";
    }

    LOGGER.info("Searching for all metadata companion files");

    String cfgFile = null, anoFile = null, recFile = null;
    String timFile = null, csvFile = null, zpoFile = null;
    String htmFile = null;

    final List<PixelsFile> tempFiles = new ArrayList<PixelsFile>();

    int dot = id.lastIndexOf(".");
    String check = dot < 0 ? id : id.substring(0, dot);
    check = check.substring(check.lastIndexOf(File.separator) + 1);

    String prefix = null;
    Arrays.sort(ls);

    for (int i=0; i<ls.length; i++) {
        int d = ls[i].lastIndexOf(".");
        while (d == -1 && i < ls.length - 1) {
            i++;
            d = ls[i].lastIndexOf(".");
        }
        String s = d < 0 ? ls[i] : ls[i].substring(0, d);

        if (s.startsWith(check) || check.startsWith(s) ||
            ((prefix != null) && (s.startsWith(prefix))))
        {
            prefix = ls[i].substring(0, d);
            if (cfgFile == null && checkSuffix(ls[i], CFG_SUFFIX)) cfgFile = ls[i];
            if (anoFile == null && checkSuffix(ls[i], ANO_SUFFIX)) anoFile = ls[i];
            if (recFile == null && checkSuffix(ls[i], REC_SUFFIX)) recFile = ls[i];
            if (timFile == null && checkSuffix(ls[i], TIM_SUFFIX)) timFile = ls[i];
            if (csvFile == null && checkSuffix(ls[i], CSV_SUFFIX)) csvFile = ls[i];
            if (zpoFile == null && checkSuffix(ls[i], ZPO_SUFFIX)) zpoFile = ls[i];
            if (htmFile == null && checkSuffix(ls[i], HTM_SUFFIX)) htmFile = ls[i];

            processImageFile(workingDirPath, ls[i], tempFiles);
        }
    }

    files = tempFiles.toArray(new PixelsFile[tempFiles.size()]);
    determineExtensionCount();
    
    CoreMetadata ms0 = core.get(0);
    ms0.imageCount = files.length;
    
    tiff = new MinimalTiffReader();
    
    addUsedFile(workingDirPath, cfgFile);
    addUsedFile(workingDirPath, anoFile);
    addUsedFile(workingDirPath, recFile);
    addUsedFile(workingDirPath, timFile);
    addUsedFile(workingDirPath, csvFile);
    addUsedFile(workingDirPath, zpoFile);
    addUsedFile(workingDirPath, htmFile);
}

private void processImageFile(String workingDirPath, String fileName, List<PixelsFile> tempFiles) {
    PixelsFile f = new PixelsFile();
    f.path = workingDirPath + fileName;

    int dot = fileName.lastIndexOf(".");
    if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
        processTiffFile(fileName, f, dot);
    } else {
        processNonTiffFile(fileName, f, dot);
    }
    
    tempFiles.add(f);
}

private void processTiffFile(String fileName, PixelsFile f, int dot) {
    if (dot - 4 >= 0 && dot - 4 < fileName.length() &&
        fileName.charAt(dot - 4) == '_')
    {
        f.firstIndex = Integer.parseInt(fileName.substring(dot - 3, dot));
    }
    else {
        f.firstIndex = -1;
    }

    if (dot - 9 >= 0 && dot - 9 < fileName.length() &&
        fileName.charAt(dot - 9) == '_')
    {
        f.extIndex = Integer.parseInt(fileName.substring(dot - 8, dot - 4));
    }
    else {
        f.firstIndex = -1;
        f.extIndex = 0;
    }
}

private void processNonTiffFile(String fileName, PixelsFile f, int dot) {
    try {
        if (dot - 4 >= 0 && dot - 4 < fileName.length() &&
            fileName.charAt(dot - 4) == '_')
        {
            f.firstIndex = Integer.parseInt(fileName.substring(dot - 3, dot));
        }
        else {
            f.firstIndex = -1;
        }

        String ext = dot + 1 < fileName.length() ? fileName.substring(dot + 1) : "";
        f.extIndex = Integer.parseInt(ext, 16);
        isTiff = false;
    }
    catch (NumberFormatException exc) {
        LOGGER.debug("Failed to parse file extension", exc);
    }
}

private void determineExtensionCount() {
    LOGGER.info("Finding image files");
    List<Integer> foundExts = new ArrayList<Integer>();
    for (PixelsFile f : files) {
        if (!foundExts.contains(f.extIndex)) {
            foundExts.add(f.extIndex);
        }
    }
    extCount = foundExts.size();
}

private void parseMetadataFiles() throws IOException {
    // Implementation would go here based on existing logic
}

private void populateCoreMetadata() throws FormatException, IOException {
    // Implementation would go here based on existing logic
}

private void populateMetadataStore() throws FormatException {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    
    // populate Image element
    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateExtendedMetadata(store);
    }
}

private void populateExtendedMetadata(MetadataStore store) {
    // populate Dimensions element
    Length sizeX = FormatTools.getPhysicalSizeX(pixelSizeX);
    Length sizeY = FormatTools.getPhysicalSizeY(pixelSizeY);

    if (sizeX != null) {
        store.setPixelsPhysicalSizeX(sizeX, 0);
    }
    if (sizeY != null) {
        store.setPixelsPhysicalSizeY(sizeY, 0);
    }

    // link Instrument and Image
    String instrumentID = MetadataTools.createLSID("Instrument", 0);
    store.setInstrumentID(instrumentID, 0);
    store.setImageInstrumentRef(instrumentID, 0);
}