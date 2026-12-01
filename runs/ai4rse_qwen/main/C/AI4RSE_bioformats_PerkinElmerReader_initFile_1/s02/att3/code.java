protected void initFile(String id) throws FormatException, IOException {
    if (currentId != null && (id.equals(currentId) || isUsedFile(id))) return;

    LOGGER.info("Finding HTML companion file");
    String htmlId = findHtmlCompanionFile(id);
    super.initFile(htmlId);

    initializeFileLists();
    findAndProcessMetadataFiles(htmlId);
    
    LOGGER.info("Parsing metadata values");
    MetadataParseResult metadataResult = parseMetadataFiles();
    
    LOGGER.info("Populating metadata");
    populateCoreMetadata();
    populateMetadataStore(metadataResult);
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

private void findAndProcessMetadataFiles(String id) throws IOException {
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
    ms0.imageCount = 0;
    for (PixelsFile f : files) {
      allFiles.add(f.path);
      ms0.imageCount++;
      if (f.firstIndex < 0 && files.length > extCount) {
        ms0.imageCount += ((files.length - 1) / (extCount - 1)) - 1;
      }
    }
    
    tiff = new MinimalTiffReader();
    
    addUsedFile(workingDirPath, cfgFile);
    addUsedFile(workingDirPath, anoFile);
    addUsedFile(workingDirPath, recFile);
    addUsedFile(workingDirPath, timFile);
    if (timFile != null) timFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(workingDirPath, csvFile);
    if (csvFile != null) csvFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(workingDirPath, zpoFile);
    if (zpoFile != null) zpoFile = allFiles.get(allFiles.size() - 1);
    addUsedFile(workingDirPath, htmFile);
    if (htmFile != null) htmFile = allFiles.get(allFiles.size() - 1);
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

private static class MetadataParseResult {
    final List<Double> exposureTimes;
    final List<Double> zPositions;
    final List<Double> emWaves;
    final List<Double> exWaves;
    
    MetadataParseResult(List<Double> exposureTimes, List<Double> zPositions, 
                       List<Double> emWaves, List<Double> exWaves) {
        this.exposureTimes = exposureTimes;
        this.zPositions = zPositions;
        this.emWaves = emWaves;
        this.exWaves = exWaves;
    }
}

private MetadataParseResult parseMetadataFiles() throws IOException {
    // Locate the HTML file in allFiles list
    String htmFile = null;
    for (String filePath : allFiles) {
        if (checkSuffix(filePath, HTM_SUFFIX)) {
            htmFile = filePath;
            break;
        }
    }
    
    // Parse known file types
    for (String filePath : allFiles) {
        if (checkSuffix(filePath, TIM_SUFFIX)) {
            parseTimFile(filePath);
        } else if (checkSuffix(filePath, CSV_SUFFIX)) {
            parseCSVFile(filePath);
        } else if (checkSuffix(filePath, ZPO_SUFFIX)) {
            parseZpoFile(filePath);
        }
    }
    
    // Parse HTML file for additional metadata
    final List<Double> exposureTimes = new ArrayList<Double>();
    final List<Double> zPositions = new ArrayList<Double>();
    final List<Double> emWaves = new ArrayList<Double>();
    final List<Double> exWaves = new ArrayList<Double>();

    if (htmFile != null) {
      String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);

      for (int j=0; j<tokens.length; j++) {
        if (tokens[j].indexOf('<') != -1) tokens[j] = "";
      }

      for (int j=0; j<tokens.length-1; j+=2) {
        if (tokens[j].indexOf("Exposure") != -1) {
          addGlobalMeta("Camera Data " + tokens[j].charAt(13), tokens[j]);

          int ndx = tokens[j].indexOf("Exposure") + 9;
          String exposure =
            tokens[j].substring(ndx, tokens[j].indexOf(" ", ndx)).trim();
          if (exposure.endsWith(",")) {
            exposure = exposure.substring(0, exposure.length() - 1);
          }
          exposureTimes.add(Double.parseDouble(exposure) / 1000);

          if (tokens[j].indexOf("nm") != -1) {
            int nmIndex = tokens[j].indexOf("nm");
            int paren = tokens[j].lastIndexOf("(", nmIndex);
            int slash = tokens[j].lastIndexOf("/", nmIndex);
            if (slash == -1) slash = nmIndex;
            emWaves.add(
              DataTools.parseDouble(tokens[j].substring(paren + 1, slash).trim()));
            if (tokens[j].indexOf("nm", nmIndex + 3) != -1) {
              nmIndex = tokens[j].indexOf("nm", nmIndex + 3);
              paren = tokens[j].lastIndexOf(" ", nmIndex);
              slash = tokens[j].lastIndexOf("/", nmIndex);
              if (slash == -1) slash = nmIndex + 2;
              exWaves.add(
                DataTools.parseDouble(tokens[j].substring(paren + 1, slash).trim()));
            }
          }

          j--;
        }
        else if (tokens[j + 1].trim().equals("Slice Z positions")) {
          for (int q=j + 2; q<tokens.length; q++) {
            if (!tokens[q].trim().equals("")) {
              try {
                zPositions.add(DataTools.parseDouble(tokens[q].trim()));
              }
              catch (NumberFormatException e) { }
            }
          }
        }
        else if (!tokens[j].trim().equals("")) {
          tokens[j] = tokens[j].trim();
          tokens[j + 1] = tokens[j + 1].trim();
          parseKeyValue(tokens[j], tokens[j + 1]);
        }
      }
    }
    
    return new MetadataParseResult(exposureTimes, zPositions, emWaves, exWaves);
}

private void populateCoreMetadata() throws FormatException, IOException {
    CoreMetadata ms0 = core.get(0);
    
    // parse details to get number of wavelengths and timepoints
    if (details != null) {
      String[] tokens = details.split("\\s");
      int n = 0;
      for (String token : tokens) {
        if (token.equals("Wavelengths")) ms0.sizeC = n;
        else if (token.equals("Frames")) ms0.sizeT = n;
        else if (token.equals("Slices")) ms0.sizeZ = n;
        try {
          n = Integer.parseInt(token);
        }
        catch (NumberFormatException e) { n = 0; }
      }
    }

    if (files.length == 0) {
      throw new FormatException("TIFF files not found.");
    }

    if (isTiff) {
      tiff.setId(getFile(0));
      ms0.pixelType = tiff.getPixelType();
    }
    else {
      int bpp = 0;
      try (RandomAccessInputStream tmp = new RandomAccessInputStream(getFile(0))) {
        bpp = (int) (tmp.length() - 6) / (getSizeX() * getSizeY());
      }
      if (bpp % 3 == 0) bpp /= 3;
      ms0.pixelType = FormatTools.pixelTypeFromBytes(bpp, false, false);
    }

    if (getSizeZ() <= 0) ms0.sizeZ = 1;
    if (getSizeC() <= 0) ms0.sizeC = 1;

    if (getSizeT() <= 0 || getImageCount() % (getSizeZ() * getSizeC()) == 0) {
      ms0.sizeT = getImageCount() / (getSizeZ() * getSizeC());
    }
    else {
      ms0.imageCount = getSizeZ() * getSizeC() * getSizeT();
      if (getImageCount() > files.length) {
        ms0.imageCount = files.length;
        ms0.sizeT = getImageCount() / (getSizeZ() * getSizeC());
      }
    }

    ms0.dimensionOrder = "XYCTZ";
    ms0.rgb = isTiff ? tiff.isRGB() : false;
    ms0.interleaved = false;
    ms0.littleEndian = isTiff ? tiff.isLittleEndian() : true;
    ms0.metadataComplete = true;
    ms0.indexed = isTiff ? tiff.isIndexed() : false;
    ms0.falseColor = false;

    if (getImageCount() != getSizeZ() * getSizeC() * getSizeT()) {
      ms0.imageCount = getSizeZ() * getSizeC() * getSizeT();
    }

    if (!isTiff && extCount > getSizeT()) {
      extCount = getSizeT() * getSizeC();
    }
}

private void populateMetadataStore(MetadataParseResult metadataResult) throws FormatException {
    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);
    
    // populate Image element
    if (finishTime != null) {
        Timestamp timestamp = Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
        if (timestamp != null)
            store.setImageAcquisitionDate(timestamp, 0);
    }

    if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
        populateExtendedMetadata(store, metadataResult);
    }
}

private void populateExtendedMetadata(MetadataStore store, MetadataParseResult metadataResult) {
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

    // populate LogicalChannel element
    for (int i=0; i<getEffectiveSizeC(); i++) {
        if (i < metadataResult.emWaves.size()) {
          Length em = FormatTools.getEmissionWavelength(metadataResult.emWaves.get(i));
          if (em != null) {
            store.setChannelEmissionWavelength(em, 0, i);
          }
        }
        if (i < metadataResult.exWaves.size()) {
          Length ex = FormatTools.getExcitationWavelength(metadataResult.exWaves.get(i));
          if (ex != null) {
            store.setChannelExcitationWavelength(ex, 0, i);
          }
        }
    }

    // populate PlaneTiming and StagePosition
    long start = 0, end = 0;
    if (startTime != null) {
        start = DateTools.getTime(startTime, DATE_FORMAT);
    }
    if (finishTime != null) {
        end = DateTools.getTime(finishTime, DateTools.ISO8601_FORMAT);
    }

    double secondsPerPlane = (double) (end - start) / getImageCount() / 1000;

    for (int i=0; i<getImageCount(); i++) {
        int[] zct = getZCTCoords(i);
        store.setPlaneDeltaT(new Time(i * secondsPerPlane, UNITS.SECOND), 0, i);
        
        if (zct[1] < metadataResult.exposureTimes.size() && metadataResult.exposureTimes.get(zct[1]) != null) {
          store.setPlaneExposureTime(new Time(metadataResult.exposureTimes.get(zct[1]), UNITS.SECOND), 0, i);
        }

        if (zct[0] < metadataResult.zPositions.size()) {
          final Double zPosition = metadataResult.zPositions.get(zct[0]);
          final Length xl = new Length(0d, UNITS.REFERENCEFRAME);
          final Length yl = new Length(0d, UNITS.REFERENCEFRAME);
          final Length zl;
          if (zPosition == null) {
              zl = null;
          } else {
              zl = new Length(zPosition, UNITS.REFERENCEFRAME);
          }
          store.setPlanePositionX(xl, 0, i);
          store.setPlanePositionY(yl, 0, i);
          store.setPlanePositionZ(zl, 0, i);
        }
    }
}