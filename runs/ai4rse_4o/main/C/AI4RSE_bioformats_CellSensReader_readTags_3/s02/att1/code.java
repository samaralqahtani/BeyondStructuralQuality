private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        if (!isValidHeader(vsi)) return;

        long fp = vsi.getFilePointer();
        HeaderData headerData = readHeader(vsi);
        if (!isValidDataFieldOffset(fp, headerData.dataFieldOffset, vsi)) return;

        vsi.seek(fp + headerData.dataFieldOffset);
        int tagCount = headerData.flags & 0xfffffff;
        if (!isValidTagCount(tagCount, vsi)) return;

        parseTags(vsi, tagCount, populateMetadata, tagPrefix, fp);
    } catch (Exception e) {
        LOGGER.debug("Failed to read all tags", e);
    }
}

private boolean isValidHeader(RandomAccessInputStream vsi) throws IOException {
    long fp = vsi.getFilePointer();
    if (fp + 24 >= vsi.length()) return false;
    LOGGER.debug("reading tag container data from {}", fp);
    return true;
}

private HeaderData readHeader(RandomAccessInputStream vsi) throws IOException {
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

    return new HeaderData(headerSize, version, volumeVersion, dataFieldOffset, flags);
}

private boolean isValidDataFieldOffset(long fp, long dataFieldOffset, RandomAccessInputStream vsi) throws IOException {
    if (fp + dataFieldOffset < 0 || fp + dataFieldOffset >= vsi.length()) return false;
    return true;
}

private boolean isValidTagCount(int tagCount, RandomAccessInputStream vsi) throws IOException {
    if (tagCount > vsi.length()) return false;
    LOGGER.debug("parsing {} tags from {}", tagCount, vsi.getFilePointer());
    return true;
}

private void parseTags(RandomAccessInputStream vsi, int tagCount, boolean populateMetadata, String tagPrefix, long fp) throws IOException, FormatException {
    for (int i = 0; i < tagCount; i++) {
        if (!isValidTagField(vsi)) break;

        TagData tagData = readTagData(vsi);
        LOGGER.debug("  tag #{}: {}", i, tagData);

        if (tagData.tag < 0) {
            skipInvalidTag(vsi, tagData.dataSize);
            return;
        }

        processTag(vsi, tagData, populateMetadata, tagPrefix, fp);
    }
}

private boolean isValidTagField(RandomAccessInputStream vsi) throws IOException {
    return vsi.getFilePointer() + 16 < vsi.length();
}

private TagData readTagData(RandomAccessInputStream vsi) throws IOException {
    int fieldType = vsi.readInt();
    int tag = vsi.readInt();
    long nextField = vsi.readInt() & 0xffffffffL;
    int dataSize = vsi.readInt();

    return new TagData(fieldType, tag, nextField, dataSize);
}

private void skipInvalidTag(RandomAccessInputStream vsi, int dataSize) throws IOException {
    if (dataSize + vsi.getFilePointer() < vsi.length()) {
        vsi.skipBytes(dataSize);
    }
}

private void processTag(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata, String tagPrefix, long fp) throws IOException, FormatException {
    boolean extendedField = isExtendedField(tagData.fieldType);
    int realType = tagData.fieldType & 0xffffff;

    if (extendedField) {
        handleExtendedField(vsi, tagData, populateMetadata, tagPrefix);
    } else {
        handleStandardField(vsi, tagData, populateMetadata, tagPrefix);
    }

    moveToNextField(vsi, tagData, fp);
}

private boolean isExtendedField(int fieldType) {
    return ((fieldType & 0x10000000) >> 28) == 1;
}

private void handleExtendedField(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata, String tagPrefix) throws IOException, FormatException {
    if (tagData.realType == NEW_VOLUME_HEADER) {
        processNewVolumeHeader(vsi, tagData, populateMetadata, tagPrefix);
    } else if (tagData.realType == PROPERTY_SET_VOLUME || tagData.realType == NEW_MDIM_VOLUME_HEADER) {
        processPropertySetVolume(vsi, tagData, tagPrefix);
    }
}

private void processNewVolumeHeader(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata, String tagPrefix) throws IOException, FormatException {
    long endPointer = vsi.getFilePointer() + tagData.dataSize;
    while (vsi.getFilePointer() < endPointer && vsi.getFilePointer() < vsi.length()) {
        long start = vsi.getFilePointer();
        readTags(vsi, populateMetadata, getVolumeName(tagData.tag));
        if (start >= vsi.getFilePointer()) break;
    }
}

private void processPropertySetVolume(RandomAccessInputStream vsi, TagData tagData, String tagPrefix) throws IOException, FormatException {
    String tagName = tagData.realType == NEW_MDIM_VOLUME_HEADER ? getVolumeName(tagData.tag) : tagPrefix;
    readTags(vsi, tagData.tag != 2037, tagName);
}

private void handleStandardField(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata, String tagPrefix) throws IOException {
    String tagName = getTagName(tagData.tag);
    String value = readFieldValue(vsi, tagData);

    if (populateMetadata) {
        storeMetadata(tagPrefix, tagName, value, tagData.tag);
    }
}

private String readFieldValue(RandomAccessInputStream vsi, TagData tagData) throws IOException {
    if (isInlineData(tagData.fieldType)) {
        return String.valueOf(tagData.dataSize);
    }
    return readNonInlineData(vsi, tagData.realType, tagData.dataSize);
}

private boolean isInlineData(int fieldType) {
    return ((fieldType & 0x40000000) >> 30) == 1;
}

private String readNonInlineData(RandomAccessInputStream vsi, int realType, int dataSize) throws IOException {
    // Simplified reading logic for brevity
    switch (realType) {
        case CHAR:
        case UCHAR:
            return String.valueOf(vsi.read());
        case SHORT:
        case USHORT:
            return String.valueOf(vsi.readShort());
        case INT:
        case UINT:
            return String.valueOf(vsi.readInt());
        case LONG:
        case ULONG:
            return String.valueOf(vsi.readLong());
        case FLOAT:
            return String.valueOf(vsi.readFloat());
        case DOUBLE:
            return String.valueOf(vsi.readDouble());
        default:
            return "Unknown";
    }
}

private void storeMetadata(String tagPrefix, String tagName, String value, int tag) {
    if (tagName != null) {
        addGlobalMetaList(tagPrefix + tagName, value);
    }
}

private void moveToNextField(RandomAccessInputStream vsi, TagData tagData, long fp) throws IOException {
    if (tagData.nextField == 0) return;

    long nextFieldPointer = fp + tagData.nextField;
    if (nextFieldPointer < vsi.length() && nextFieldPointer >= 0) {
        vsi.seek(nextFieldPointer);
    }
}

private static class HeaderData {
    int headerSize;
    int version;
    int volumeVersion;
    long dataFieldOffset;
    int flags;

    HeaderData(int headerSize, int version, int volumeVersion, long dataFieldOffset, int flags) {
        this.headerSize = headerSize;
        this.version = version;
        this.volumeVersion = volumeVersion;
        this.dataFieldOffset = dataFieldOffset;
        this.flags = flags;
    }
}

private static class TagData {
    int fieldType;
    int tag;
    long nextField;
    int dataSize;

    TagData(int fieldType, int tag, long nextField, int dataSize) {
        this.fieldType = fieldType;
        this.tag = tag;
        this.nextField = nextField;
        this.dataSize = dataSize;
    }
}