private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        TagContainerContext context = new TagContainerContext(vsi.getFilePointer());
        
        if (!readTagContainerHeader(vsi, context)) {
            return;
        }
        
        vsi.seek(context.headerFp + context.dataFieldOffset);
        if (vsi.getFilePointer() >= vsi.length()) {
            return;
        }

        LOGGER.debug("parsing {} tags from {}", context.tagCount, vsi.getFilePointer());
        if (context.tagCount > vsi.length()) {
            return;
        }

        processTags(vsi, populateMetadata, tagPrefix, context);
    } catch (Exception e) {
        LOGGER.debug("Failed to read all tags", e);
    }
}

private boolean readTagContainerHeader(RandomAccessInputStream vsi, TagContainerContext context) throws IOException {
    long fp = context.headerFp;
    if (fp + 24 >= vsi.length()) {
        return false;
    }
    
    LOGGER.debug("reading tag container data from {}", fp);
    int headerSize = vsi.readShort();
    int version = vsi.readShort();
    int volumeVersion = vsi.readInt();
    long dataFieldOffset = vsi.readLong();
    int flags = vsi.readInt();
    vsi.skipBytes(4);
    
    LOGGER.debug("  headerSize = {}", headerSize);
    LOGGER.debug("  version = {}", version);
    LOGGER.debug("  volumeVersion = {}", volumeVersion);
    LOGGER.debug("  dataFieldOffset = {}", dataFieldOffset);
    LOGGER.debug("  flags = {}", flags);

    int tagCount = flags & 0xfffffff;
    if (fp + dataFieldOffset < 0) {
        return false;
    }

    context.dataFieldOffset = dataFieldOffset;
    context.tagCount = tagCount;
    return true;
}

private void processTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix, TagContainerContext context) throws IOException, FormatException {
    for (int i = 0; i < context.tagCount; i++) {
        if (vsi.getFilePointer() + 16 >= vsi.length()) {
            break;
        }

        TagField tagField = readTagField(vsi, i);
        if (tagField == null) {
            return;
        }

        updateMetadataIndex(tagField.tag);
        ensurePyramidCapacity();

        if (tagField.isExtendedNewVolumeHeader()) {
            handleExtendedNewVolumeHeader(vsi, populateMetadata, tagField);
        } else if (tagField.isExtendedPropertySetVolume()) {
            handleExtendedPropertySetVolume(vsi, tagPrefix, tagField);
        } else {
            handleRegularTag(vsi, populateMetadata, tagPrefix, tagField, context);
        }

        if (!seekToNextField(vsi, context.headerFp, tagField.nextField, tagField.dataSize, tagField.tag)) {
            break;
        }
    }
}

private TagField readTagField(RandomAccessInputStream vsi, int index) throws IOException {
    int fieldType = vsi.readInt();
    int tag = vsi.readInt();
    long nextField = vsi.readInt() & 0xffffffffL;
    int dataSize = vsi.readInt();

    LOGGER.debug("  tag #{}: fieldType={}, tag={}, nextField={}, dataSize={}",
            new Object[]{index, fieldType, tag, nextField, dataSize});

    TagField tagField = new TagField(fieldType, tag, nextField, dataSize);
    
    if (tagField.extraTag) {
        tagField.secondTag = vsi.readInt();
    }
    
    LOGGER.debug("  inlineData = {}", tagField.inlineData);
    LOGGER.debug("  extraTag = {}", tagField.extraTag);
    LOGGER.debug("  extendedField = {}", tagField.extendedField);
    LOGGER.debug("  realType = {}", tagField.realType);

    if (tag < 0) {
        if (!tagField.inlineData && dataSize + vsi.getFilePointer() < vsi.length()) {
            vsi.skipBytes(dataSize);
        }
        return null;
    }

    return tagField;
}

private void updateMetadataIndex(int tag) {
    if (tag == EXTERNAL_FILE_PROPERTIES && previousTag == IMAGE_FRAME_VOLUME) {
        metadataIndex++;
    } else if (tag == DOCUMENT_PROPERTIES || tag == SLIDE_PROPERTIES) {
        metadataIndex = -1;
    }
    previousTag = tag;
}

private void ensurePyramidCapacity() {
    while (metadataIndex >= pyramids.size()) {
        pyramids.add(new Pyramid());
    }
}

private void handleExtendedNewVolumeHeader(RandomAccessInputStream vsi, boolean populateMetadata, TagField tagField) throws IOException {
    if (tagField.tag == DIMENSION_DESCRIPTION_VOLUME) {
        dimensionTag = tagField.secondTag;
        inDimensionProperties = true;
    }
    
    long endPointer = vsi.getFilePointer() + tagField.dataSize;
    while (vsi.getFilePointer() < endPointer && vsi.getFilePointer() < vsi.length()) {
        long start = vsi.getFilePointer();
        readTags(vsi, populateMetadata || inDimensionProperties, getVolumeName(tagField.tag));
        long end = vsi.getFilePointer();
        if (start >= end) {
            break;
        }
    }
    
    if (tagField.tag == DIMENSION_DESCRIPTION_VOLUME) {
        inDimensionProperties = false;
        foundChannelTag = false;
    }
}

private void handleExtendedPropertySetVolume(RandomAccessInputStream vsi, String tagPrefix, TagField tagField) throws IOException {
    String tagName = tagField.realType == NEW_MDIM_VOLUME_HEADER ? 
                     getVolumeName(tagField.tag) : tagPrefix;
                     
    if (tagName.isEmpty() && tagField.realType == NEW_MDIM_VOLUME_HEADER) {
        tagName = getVolumeTagName(tagField.tag);
    }
    
    readTags(vsi, tagField.tag != 2037, tagName);
}

private String getVolumeTagName(int tag) {
    switch (tag) {
        case Z_START: return "Z start position";
        case Z_INCREMENT: return "Z increment";
        case Z_VALUE: return "Z value";
        default: return "";
    }
}

private void handleRegularTag(RandomAccessInputStream vsi, boolean populateMetadata, 
                             String tagPrefix, TagField tagField, TagContainerContext context) throws IOException, FormatException {
    TagProcessingContext processingContext = new TagProcessingContext(vsi, tagPrefix, tagField);
    processingContext.tagName = getTagName(tagField.tag);
    processingContext.value = tagField.inlineData ? String.valueOf(tagField.dataSize) : " ";

    Pyramid pyramid = getActivePyramid();

    if (!tagField.inlineData && tagField.dataSize > 0) {
        processingContext.value = readTagValue(processingContext, pyramid);
    }

    if (pyramid != null) {
        processingContext.value = processPyramidMetadata(processingContext, pyramid);
    }

    processSpecialCases(processingContext);
    storeMetadataIfRequired(populateMetadata, tagPrefix, processingContext);
    updateDimensionOrderingIfRequired(processingContext);
}

private Pyramid getActivePyramid() {
    return metadataIndex < 0 ? null : pyramids.get(metadataIndex);
}

private String readTagValue(TagProcessingContext context, Pyramid pyramid) throws IOException {
    switch (context.tagField.realType) {
        case CHAR:
        case UCHAR:
            return String.valueOf(context.vsi.read());
        case SHORT:
        case USHORT:
            return String.valueOf(context.vsi.readShort());
        case INT:
        case UINT:
        case DWORD:
        case FIELD_TYPE:
        case MEM_MODEL:
        case COLOR_SPACE:
            return String.valueOf(context.vsi.readInt());
        case LONG:
        case ULONG:
        case TIMESTAMP:
            return String.valueOf(context.vsi.readLong());
        case FLOAT:
            return String.valueOf(context.vsi.readFloat());
        case DOUBLE:
        case DATE:
            return String.valueOf(context.vsi.readDouble());
        case BOOLEAN:
            return String.valueOf(context.vsi.readBoolean());
        case TCHAR:
        case UNICODE_TCHAR:
            return readTextValue(context, pyramid);
        case INT_2:
        case INT_INTERVAL:
        case INT_ARRAY_2:
        case INT_3:
        case INT_ARRAY_3:
        case INT_4:
        case INT_RECT:
        case INT_ARRAY_4:
        case INT_ARRAY_5:
        case DIM_INDEX_1:
        case DIM_INDEX_2:
        case VOLUME_INDEX:
        case PIXEL_INFO_TYPE:
            return readIntegerArrayValue(context, pyramid);
        case COMPLEX:
        case DOUBLE_2:
        case DOUBLE_INTERVAL:
        case DOUBLE_ARRAY_2:
        case DOUBLE_3:
        case DOUBLE_ARRAY_3:
        case DOUBLE_4:
        case DOUBLE_RECT:
        case DOUBLE_2_2:
        case DOUBLE_3_3:
        case DOUBLE_4_4:
            return readDoubleArrayValue(context, pyramid);
        case RGB:
            return readRGBValue(context.vsi);
        case BGR:
            return readBGRValue(context.vsi);
        default:
            return " ";
    }
}

private String readTextValue(TagProcessingContext context, Pyramid pyramid) throws IOException {
    String value = context.vsi.readString(context.tagField.dataSize);
    value = DataTools.stripString(value);

    if (context.tagField.tag == CHANNEL_NAME && pyramid != null) {
        pyramid.channelNames.add(value);
    } else if (context.tagField.tag == STACK_NAME && !value.equals("0") && pyramid != null && pyramid.name == null) {
        pyramid.name = value;
    }
    
    return value;
}

private String readIntegerArrayValue(TagProcessingContext context, Pyramid pyramid) throws IOException {
    int nValues = context.tagField.dataSize / 4;
    int[] values = new int[nValues];
    
    StringBuilder sb = new StringBuilder(nValues > 1 ? "(" : "");
    for (int i = 0; i < nValues; i++) {
        values[i] = context.vsi.readInt();
        sb.append(values[i]);
        if (i < nValues - 1) sb.append(", ");
    }
    if (nValues > 1) sb.append(")");
    
    String result = sb.toString();
    updatePyramidWithIntegerArray(context, values, pyramid);
    return result;
}

private void updatePyramidWithIntegerArray(TagProcessingContext context, int[] values, Pyramid pyramid) {
    if (pyramid == null) return;
    
    if (context.tagField.tag == IMAGE_BOUNDARY && pyramid.width == null && values.length >= 4) {
        pyramid.width = values[2];
        pyramid.height = values[3];
    } else if (context.tagField.tag == TILE_ORIGIN && values.length >= 2) {
        pyramid.tileOriginX = values[0];
        pyramid.tileOriginY = values[1];
    }
}

private String readDoubleArrayValue(TagProcessingContext context, Pyramid pyramid) throws IOException {
    int nValues = context.tagField.dataSize / 8;
    double[] values = new double[nValues];
    
    StringBuilder sb = new StringBuilder(nValues > 1 ? "(" : "");
    for (int i = 0; i < nValues; i++) {
        values[i] = context.vsi.readDouble();
        sb.append(values[i]);
        if (i < nValues - 1) sb.append(", ");
    }
    if (nValues > 1) sb.append(")");
    
    String result = sb.toString();
    updatePyramidWithDoubleArray(context, values, pyramid);
    return result;
}

private void updatePyramidWithDoubleArray(TagProcessingContext context, double[] values, Pyramid pyramid) {
    if (pyramid == null) return;
    
    if (context.tagField.tag == RWC_FRAME_SCALE && pyramid.physicalSizeX == null && values.length >= 2) {
        pyramid.physicalSizeX = values[0];
        pyramid.physicalSizeY = values[1];
    } else if (context.tagField.tag == RWC_FRAME_ORIGIN && pyramid.originX == null && values.length >= 2) {
        pyramid.originX = values[0];
        pyramid.originY = values[1];
    } else if (context.tagField.tag == VALUE && "Calibration Function ".equals(context.tagPrefix) 
               && context.tagField.realType == DOUBLE_2 && values.length >= 4 && (values.length % 2) == 0) {
        processCalibrationFunction(values);
    }
}

private void processCalibrationFunction(double[] values) {
    int nPairs = values.length / 2;
    double rawFirst = values[0];
    double calFirst = values[1];
    double rawLast = values[2 * (nPairs - 1)];
    double calLast = values[2 * (nPairs - 1) + 1];
    double dRaw = rawLast - rawFirst;
    
    if (Math.abs(dRaw) > Constants.EPSILON) {
        double slope = (calLast - calFirst) / dRaw;
        addGlobalMeta("Calibration Function Slope", slope);
        addGlobalMeta("Calibration Function Origin", calFirst);
        addGlobalMeta("Calibration Function Final", calLast);
        addGlobalMeta("Calibration Function NPoints", nPairs);
    }
}

private String readRGBValue(RandomAccessInputStream vsi) throws IOException {
    return String.format("red = %d, green = %d, blue = %d", 
                        vsi.read(), vsi.read(), vsi.read());
}

private String readBGRValue(RandomAccessInputStream vsi) throws IOException {
    int blue = vsi.read();
    int green = vsi.read();
    int red = vsi.read();
    return String.format("red = %d, green = %d, blue = %d", red, green, blue);
}

private String processPyramidMetadata(TagProcessingContext context, Pyramid pyramid) {
    try {
        switch (context.tagField.tag) {
            case STACK_TYPE:
                return getStackType(context.value);
            case DEVICE_SUBTYPE:
                String subtype = getDeviceSubtype(context.value);
                pyramid.deviceTypes.add(subtype);
                return subtype;
            case DEVICE_ID:
                pyramid.deviceIDs.add(context.value);
                break;
            case DEVICE_NAME:
                pyramid.deviceNames.add(context.value);
                break;
            case DEVICE_MANUFACTURER:
                pyramid.deviceManufacturers.add(context.value);
                break;
            case EXPOSURE_TIME:
                processExposureTime(context, pyramid);
                break;
            case CREATION_TIME:
                if (pyramid.acquisitionTime == null) {
                    pyramid.acquisitionTime = Long.parseLong(context.value);
                }
                break;
            case REFRACTIVE_INDEX:
                pyramid.refractiveIndex = DataTools.parseDouble(context.value);
                break;
            case OBJECTIVE_MAG:
                pyramid.magnification = DataTools.parseDouble(context.value);
                break;
            case NUMERICAL_APERTURE:
                pyramid.numericalAperture = DataTools.parseDouble(context.value);
                break;
            case WORKING_DISTANCE:
                pyramid.workingDistance = DataTools.parseDouble(context.value);
                break;
            case OBJECTIVE_NAME:
                pyramid.objectiveNames.add(context.value);
                break;
            case OBJECTIVE_TYPE:
                pyramid.objectiveTypes.add(Integer.parseInt(context.value));
                break;
            case BIT_DEPTH:
                pyramid.bitDepth = Integer.parseInt(context.value);
                break;
            case X_BINNING:
                pyramid.binningX = Integer.parseInt(context.value);
                break;
            case Y_BINNING:
                pyramid.binningY = Integer.parseInt(context.value);
                break;
            case CAMERA_GAIN:
                pyramid.gain = DataTools.parseDouble(context.value);
                break;
            case CAMERA_OFFSET:
                pyramid.offset = DataTools.parseDouble(context.value);
                break;
            case RED_GAIN:
                pyramid.redGain = DataTools.parseDouble(context.value);
                break;
            case GREEN_GAIN:
                pyramid.greenGain = DataTools.parseDouble(context.value);
                break;
            case BLUE_GAIN:
                pyramid.blueGain = DataTools.parseDouble(context.value);
                break;
            case RED_OFFSET:
                pyramid.redOffset = DataTools.parseDouble(context.value);
                break;
            case GREEN_OFFSET:
                pyramid.greenOffset = DataTools.parseDouble(context.value);
                break;
            case BLUE_OFFSET:
                pyramid.blueOffset = DataTools.parseDouble(context.value);
                break;
            case DEFAULT_BACKGROUND_COLOR:
                pyramid.fillColor = Byte.parseByte(context.value);
                break;
            case VALUE:
                processValueTag(context, pyramid);
                break;
        }
    } catch (NumberFormatException e) {
        LOGGER.debug("Could not parse tag " + context.tagField.tag, e);
    }
    
    return context.value;
}

private void processExposureTime(TagProcessingContext context, Pyramid pyramid) {
    long exposureTime = Long.parseLong(context.value);
    if (context.tagPrefix.length() == 0) {
        pyramid.exposureTimes.add(exposureTime);
    } else {
        pyramid.defaultExposureTime = exposureTime;
        pyramid.otherExposureTimes.add(exposureTime);
    }
}

private void processValueTag(TagProcessingContext context, Pyramid pyramid) {
    if ("Channel Wavelength ".equals(context.tagPrefix)) {
        pyramid.channelWavelengths.add(DataTools.parseDouble(context.value));
    } else if (context.tagPrefix.startsWith("Objective Working Distance")) {
        pyramid.workingDistance = DataTools.parseDouble(context.value);
    } else if ("Z start position".equals(context.tagPrefix)) {
        pyramid.zStart = DataTools.parseDouble(context.value);
    } else if ("Z increment".equals(context.tagPrefix)) {
        pyramid.zIncrement = DataTools.parseDouble(context.value);
    } else if ("Z value".equals(context.tagPrefix)) {
        pyramid.zValues.add(DataTools.parseDouble(context.value));
    } else if ("Timestamp ".equals(context.tagPrefix)) {
        pyramid.tValues.add(DataTools.parseDouble(context.value));
    }
}

private void processSpecialCases(TagProcessingContext context) {
    if (context.tagField.tag == DOCUMENT_TIME || context.tagField.tag == CREATION_TIME) {
        context.value = DateTools.convertDate(Long.parseLong(context.value) * 1000, DateTools.UNIX);
    }

    if (context.tagField.tag == HAS_EXTERNAL_FILE) {
        expectETS = Integer.parseInt(context.value) == 1;
    }
}

private void storeMetadataIfRequired(boolean populateMetadata, String tagPrefix, TagProcessingContext context) {
    if (context.tagName == null || !populateMetadata) {
        return;
    }

    if (metadataIndex >= 0) {
        addMetaList(tagPrefix + context.tagName, context.value,
                   pyramids.get(metadataIndex).originalMetadata);
    } else if (context.tagField.tag != VALUE || tagPrefix.length() > 0) {
        addGlobalMetaList(tagPrefix + context.tagName, context.value);
    }
    
    String fullName = tagPrefix + context.tagName;
    if ("Channel Wavelength Value".equals(fullName)) {
        channelCount++;
    } else if ("Z valueValue".equals(fullName)) {
        zCount++;
    }
}

private void updateDimensionOrderingIfRequired(TagProcessingContext context) throws FormatException {
    if (!inDimensionProperties || context.storedValue == null) {
        return;
    }

    Pyramid pyramid = pyramids.get(metadataIndex);
    int tag = context.tagField.tag;
    
    if (tag == Z_START && !pyramid.dimensionOrdering.containsValue(dimensionTag)) {
        pyramid.dimensionOrdering.put("Z", dimensionTag);
    } else if ((tag == TIME_START || tag == DIMENSION_VALUE_ID) &&
               !pyramid.dimensionOrdering.containsValue(dimensionTag)) {
        pyramid.dimensionOrdering.put("T", dimensionTag);
    } else if (tag == LAMBDA_START &&
               !pyramid.dimensionOrdering.containsValue(dimensionTag)) {
        pyramid.dimensionOrdering.put("L", dimensionTag);
    } else if (tag == CHANNEL_PROPERTIES && foundChannelTag &&
               !pyramid.dimensionOrdering.containsValue(dimensionTag)) {
        pyramid.dimensionOrdering.put("C", dimensionTag);
    } else if (tag == CHANNEL_PROPERTIES) {
        foundChannelTag = true;
    } else if (tag == DIMENSION_MEANING) {
        processDimensionMeaning(context.storedValue, pyramid);
    }
}

private void processDimensionMeaning(String storedValue, Pyramid pyramid) throws FormatException {
    try {
        int dimension = Integer.parseInt(storedValue);
        switch (dimension) {
            case Z:
                pyramid.dimensionOrdering.put("Z", dimensionTag);
                break;
            case T:
                pyramid.dimensionOrdering.put("T", dimensionTag);
                break;
            case LAMBDA:
                pyramid.dimensionOrdering.put("L", dimensionTag);
                break;
            case C:
                pyramid.dimensionOrdering.put("C", dimensionTag);
                break;
            case PHASE:
                pyramid.dimensionOrdering.put("P", dimensionTag);
                break;
            default:
                throw new FormatException("Invalid dimension: " + dimension);
        }
    } catch (NumberFormatException e) {
        // Ignore invalid dimension values
    }
}

private boolean seekToNextField(RandomAccessInputStream vsi, long fp, long nextField, 
                               int dataSize, int tag) throws IOException {
    if (nextField == 0 || tag == -494804095) {
        if (fp + dataSize + 32 < vsi.length() && fp + dataSize >= 0) {
            vsi.seek(fp + dataSize + 32);
        }
        return false;
    }

    if (fp + nextField < vsi.length() && fp + nextField >= 0) {
        vsi.seek(fp + nextField);
        return true;
    }
    
    return false;
}

private static class TagContainerContext {
    final long headerFp;
    long dataFieldOffset;
    int tagCount;
    
    TagContainerContext(long headerFp) {
        this.headerFp = headerFp;
    }
}

private static class TagField {
    final int fieldType;
    final int tag;
    final long nextField;
    final int dataSize;
    final int realType;
    final boolean extraTag;
    final boolean extendedField;
    final boolean inlineData;
    final boolean array;
    final boolean newVolume;
    int secondTag = -1;
    
    TagField(int fieldType, int tag, long nextField, int dataSize) {
        this.fieldType = fieldType;
        this.tag = tag;
        this.nextField = nextField;
        this.dataSize = dataSize;
        
        this.extraTag = ((fieldType & 0x8000000) >> 27) == 1;
        this.extendedField = ((fieldType & 0x10000000) >> 28) == 1;
        this.inlineData = ((fieldType & 0x40000000) >> 30) == 1;
        this.array = (!inlineData && !extendedField) && ((fieldType & 0x20000000) >> 29) == 1;
        this.newVolume = ((fieldType & 0x80000000) >> 31) == 1;
        this.realType = fieldType & 0xffffff;
    }
    
    boolean isExtendedNewVolumeHeader() {
        return extendedField && realType == NEW_VOLUME_HEADER;
    }
    
    boolean isExtendedPropertySetVolume() {
        return extendedField && (realType == PROPERTY_SET_VOLUME || realType == NEW_MDIM_VOLUME_HEADER);
    }
}

private static class TagProcessingContext {
    final RandomAccessInputStream vsi;
    final String tagPrefix;
    final TagField tagField;
    String tagName;
    String value;
    String storedValue;
    
    TagProcessingContext(RandomAccessInputStream vsi, String tagPrefix, TagField tagField) {
        this.vsi = vsi;
        this.tagPrefix = tagPrefix;
        this.tagField = tagField;
    }
}