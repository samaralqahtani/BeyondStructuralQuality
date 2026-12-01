private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        if (!isValidHeader(vsi)) return;

        long dataFieldOffset = readHeader(vsi);
        int tagCount = readTagCount(vsi);

        if (!isValidDataFieldOffset(vsi, dataFieldOffset)) return;

        vsi.seek(vsi.getFilePointer() + dataFieldOffset);
        if (!isValidFilePointer(vsi)) return;

        LOGGER.debug("parsing {} tags from {}", tagCount, vsi.getFilePointer());
        if (tagCount > vsi.length()) return;

        processTags(vsi, tagCount, populateMetadata, tagPrefix);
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

private long readHeader(RandomAccessInputStream vsi) throws IOException {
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

    return dataFieldOffset;
}

private int readTagCount(RandomAccessInputStream vsi) throws IOException {
    int flags = vsi.readInt();
    return flags & 0xfffffff;
}

private boolean isValidDataFieldOffset(RandomAccessInputStream vsi, long dataFieldOffset) throws IOException {
    long fp = vsi.getFilePointer();
    return fp + dataFieldOffset >= 0;
}

private boolean isValidFilePointer(RandomAccessInputStream vsi) throws IOException {
    return vsi.getFilePointer() < vsi.length();
}

private void processTags(RandomAccessInputStream vsi, int tagCount, boolean populateMetadata, String tagPrefix) throws IOException {
    for (int i = 0; i < tagCount; i++) {
        if (!isValidTagPointer(vsi)) break;

        TagData tagData = readTagData(vsi);
        if (!isValidTag(tagData)) continue;

        handleTag(vsi, tagData, populateMetadata, tagPrefix);
    }
}

private boolean isValidTagPointer(RandomAccessInputStream vsi) throws IOException {
    return vsi.getFilePointer() + 16 < vsi.length();
}

private TagData readTagData(RandomAccessInputStream vsi) throws IOException {
    int fieldType = vsi.readInt();
    int tag = vsi.readInt();
    long nextField = vsi.readInt() & 0xffffffffL;
    int dataSize = vsi.readInt();

    LOGGER.debug("  tag: fieldType={}, tag={}, nextField={}, dataSize={}", fieldType, tag, nextField, dataSize);

    return new TagData(fieldType, tag, nextField, dataSize);
}

private boolean isValidTag(TagData tagData) {
    return tagData.tag >= 0;
}

private void handleTag(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata, String tagPrefix) throws IOException {
    if (tagData.isExtendedField()) {
        handleExtendedField(vsi, tagData, populateMetadata, tagPrefix);
    } else {
        handleStandardField(vsi, tagData, populateMetadata, tagPrefix);
    }

    if (tagData.nextField == 0 || tagData.tag == -494804095) {
        skipToNextField(vsi, tagData);
    } else {
        seekToNextField(vsi, tagData);
    }
}

private void handleExtendedField(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata, String tagPrefix) throws IOException {
    if (tagData.isNewVolumeHeader()) {
        processNewVolumeHeader(vsi, tagData, populateMetadata, tagPrefix);
    } else if (tagData.isPropertySetVolume()) {
        processPropertySetVolume(vsi, tagData, tagPrefix);
    }
}

private void handleStandardField(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata, String tagPrefix) throws IOException {
    String tagName = getTagName(tagData.tag);
    String value = readFieldValue(vsi, tagData);

    if (populateMetadata) {
        storeMetadata(tagPrefix, tagName, value);
    }
}

private void processNewVolumeHeader(RandomAccessInputStream vsi, TagData tagData, boolean populateMetadata, String tagPrefix) throws IOException {
    long endPointer = vsi.getFilePointer() + tagData.dataSize;
    while (vsi.getFilePointer() < endPointer && vsi.getFilePointer() < vsi.length()) {
        long start = vsi.getFilePointer();
        readTags(vsi, populateMetadata, getVolumeName(tagData.tag));
        if (start >= vsi.getFilePointer()) break;
    }
}

private void processPropertySetVolume(RandomAccessInputStream vsi, TagData tagData, String tagPrefix) throws IOException {
    String tagName = tagData.isNewMdimVolumeHeader() ? getVolumeName(tagData.tag) : tagPrefix;
    readTags(vsi, tagData.tag != 2037, tagName);
}

private String readFieldValue(RandomAccessInputStream vsi, TagData tagData) throws IOException {
    if (tagData.isInlineData()) {
        return String.valueOf(tagData.dataSize);
    } else {
        return readNonInlineData(vsi, tagData);
    }
}

private String readNonInlineData(RandomAccessInputStream vsi, TagData tagData) throws IOException {
    // Simplified logic for reading non-inline data
    // Add specific cases as needed
    return "Non-inline data";
}

private void storeMetadata(String tagPrefix, String tagName, String value) {
    // Simplified logic for storing metadata
    // Add specific cases as needed
}

private void skipToNextField(RandomAccessInputStream vsi, TagData tagData) throws IOException {
    long fp = vsi.getFilePointer();
    if (fp + tagData.dataSize + 32 < vsi.length() && fp + tagData.dataSize >= 0) {
        vsi.seek(fp + tagData.dataSize + 32);
    }
}

private void seekToNextField(RandomAccessInputStream vsi, TagData tagData) throws IOException {
    long fp = vsi.getFilePointer();
    if (fp + tagData.nextField < vsi.length() && fp + tagData.nextField >= 0) {
        vsi.seek(fp + tagData.nextField);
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

    boolean isExtendedField() {
        return (fieldType & 0x10000000) >> 28 == 1;
    }

    boolean isNewVolumeHeader() {
        return (fieldType & 0xffffff) == NEW_VOLUME_HEADER;
    }

    boolean isPropertySetVolume() {
        return (fieldType & 0xffffff) == PROPERTY_SET_VOLUME;
    }

    boolean isNewMdimVolumeHeader() {
        return (fieldType & 0xffffff) == NEW_MDIM_VOLUME_HEADER;
    }

    boolean isInlineData() {
        return (fieldType & 0x40000000) >> 30 == 1;
    }
}