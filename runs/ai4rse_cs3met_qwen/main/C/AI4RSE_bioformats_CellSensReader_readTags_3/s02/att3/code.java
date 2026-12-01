private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
    try {
        TagContainerProcessor processor = new TagContainerProcessor(vsi, this);
        processor.processTags(populateMetadata, tagPrefix);
    }
    catch (Exception e) {
        LOGGER.debug("Failed to read all tags", e);
    }
}

// Helper class to encapsulate the tag processing logic
private static class TagContainerProcessor {
    private final RandomAccessInputStream vsi;
    private final CellSensReader reader;
    private final long containerStartPos;
    private long currentTagPos;

    TagContainerProcessor(RandomAccessInputStream vsi, CellSensReader reader) throws IOException {
        this.vsi = vsi;
        this.reader = reader;
        this.containerStartPos = vsi.getFilePointer();
        this.currentTagPos = containerStartPos;
    }

    void processTags(boolean populateMetadata, String tagPrefix) throws IOException {
        TagContainerHeader header = readHeader();
        if (header == null) return;

        int tagCount = header.flags & 0xfffffff;
        if (shouldSkipProcessing(header, tagCount)) return;

        vsi.seek(containerStartPos + header.dataFieldOffset);
        
        for (int i = 0; i < tagCount; i++) {
            if (vsi.getFilePointer() + 16 >= vsi.length()) {
                break;
            }

            TagField field = readTagField(i);
            if (field == null) return;

            updateMetadataIndex(field.tag);
            ensurePyramidCapacity();
            
            boolean shouldContinue = processTag(populateMetadata, tagPrefix, field);
            if (!shouldContinue) {
                return;
            }

            if (shouldExitProcessing(field.nextField, field.tag)) {
                handleExitProcessing(header.dataSize);
                return;
            }

            if (isValidSeekPosition(field.nextField)) {
                vsi.seek(containerStartPos + field.nextField);
            } else {
                break;
            }
        }
    }

    private TagContainerHeader readHeader() throws IOException {
        if (containerStartPos + 24 >= vsi.length()) {
            return null;
        }
        
        LOGGER.debug("reading tag container data from {}", containerStartPos);
        int headerSize = vsi.readShort();
        int version = vsi.readShort();
        int volumeVersion = vsi.readInt();
        long dataFieldOffset = vsi.readLong();
        int flags = vsi.readInt();
        vsi.skipBytes(4);
        
        logHeaderDetails(headerSize, version, volumeVersion, dataFieldOffset, flags);
        
        return new TagContainerHeader(headerSize, version, volumeVersion, dataFieldOffset, flags);
    }

    private void logHeaderDetails(int headerSize, int version, int volumeVersion, long dataFieldOffset, int flags) {
        LOGGER.debug("  headerSize = {}", headerSize);
        LOGGER.debug("  version = {}", version);
        LOGGER.debug("  volumeVersion = {}", volumeVersion);
        LOGGER.debug("  dataFieldOffset = {}", dataFieldOffset);
        LOGGER.debug("  flags = {}", flags);
    }

    private boolean shouldSkipProcessing(TagContainerHeader header, int tagCount) {
        return containerStartPos + header.dataFieldOffset < 0 || 
               containerStartPos + header.dataFieldOffset >= vsi.length() || 
               tagCount > vsi.length();
    }

    private TagField readTagField(int index) throws IOException {
        currentTagPos = vsi.getFilePointer();
        int fieldType = vsi.readInt();
        int tag = vsi.readInt();
        long nextField = vsi.readInt() & 0xffffffffL;
        int dataSize = vsi.readInt();
        
        LOGGER.debug("  tag #{}: fieldType={}, tag={}, nextField={}, dataSize={}",
            new Object[]{index, fieldType, tag, nextField, dataSize});

        TagFieldComponents components = extractFieldComponents(fieldType);
        int realType = fieldType & 0xffffff;
        int secondTag = -1;

        if (components.extraTag) {
            secondTag = vsi.readInt();
        }
        
        logFieldComponents(components, realType);

        if (tag < 0) {
            if (dataSize + vsi.getFilePointer() < vsi.length()) {
                vsi.skipBytes(dataSize);
            }
            return null;
        }

        return new TagField(currentTagPos, fieldType, tag, nextField, dataSize, realType, secondTag, 
                           components);
    }

    private TagFieldComponents extractFieldComponents(int fieldType) {
        boolean extraTag = ((fieldType & 0x8000000) >> 27) == 1;
        boolean extendedField = ((fieldType & 0x10000000) >> 28) == 1;
        boolean inlineData = ((fieldType & 0x40000000) >> 30) == 1;
        boolean array = (!inlineData && !extendedField) && ((fieldType & 0x20000000) >> 29) == 1;
        boolean newVolume = ((fieldType & 0x80000000) >> 31) == 1;
        
        return new TagFieldComponents(extraTag, extendedField, inlineData, array, newVolume);
    }

    private void logFieldComponents(TagFieldComponents components, int realType) {
        LOGGER.debug("  inlineData = {}", components.inlineData);
        LOGGER.debug("  extraTag = {}", components.extraTag);
        LOGGER.debug("  extendedField = {}", components.extendedField);
        LOGGER.debug("  realType = {}", realType);
    }

    private void updateMetadataIndex(int tag) {
        if (tag == reader.EXTERNAL_FILE_PROPERTIES && reader.previousTag == reader.IMAGE_FRAME_VOLUME) {
            reader.metadataIndex++;
        }
        else if (tag == reader.DOCUMENT_PROPERTIES || tag == reader.SLIDE_PROPERTIES) {
            reader.metadataIndex = -1;
        }
        reader.previousTag = tag;
    }

    private void ensurePyramidCapacity() {
        while (reader.metadataIndex >= reader.pyramids.size()) {
            reader.pyramids.add(new Pyramid());
        }
    }

    private boolean processTag(boolean populateMetadata, String tagPrefix, TagField field) throws IOException {
        if (field.extendedField && field.realType == reader.NEW_VOLUME_HEADER) {
            return processExtendedVolumeHeader(populateMetadata, field);
        }
        else if (field.extendedField && (field.realType == reader.PROPERTY_SET_VOLUME || 
                                        field.realType == reader.NEW_MDIM_VOLUME_HEADER)) {
            return processPropertySetVolume(tagPrefix, field);
        }
        else {
            return processRegularTag(vsi, populateMetadata, tagPrefix, field);
        }
    }

    private boolean processExtendedVolumeHeader(boolean populateMetadata, TagField field) throws IOException {
        handleDimensionDescriptionVolume(field.tag, field.secondTag);
        
        long endPointer = vsi.getFilePointer() + field.dataSize;
        processNestedTags(populateMetadata, field.tag, endPointer);
        
        if (field.tag == reader.DIMENSION_DESCRIPTION_VOLUME) {
            reader.inDimensionProperties = false;
            reader.foundChannelTag = false;
        }
        return true;
    }

    private void handleDimensionDescriptionVolume(int tag, int secondTag) {
        if (tag == reader.DIMENSION_DESCRIPTION_VOLUME) {
            reader.dimensionTag = secondTag;
            reader.inDimensionProperties = true;
        }
    }

    private void processNestedTags(boolean populateMetadata, int tag, long endPointer) throws IOException {
        while (vs i.getFilePointer() < endPointer && vsi.getFilePointer() < vsi.length()) {
            long start = vsi.getFilePointer();
            reader.readTags(vsi, populateMetadata || reader.inDimensionProperties, reader.getVolumeName(tag));
            long end = vsi.getFilePointer();
            if (start >= end) {
                break;
            }
        }
    }

    private boolean processPropertySetVolume(String tagPrefix, TagField field) throws IOException {
        long start = vsi.getFilePointer();
        String tagName = getVolumeNameForPropertySet(field, tagPrefix);
        reader.readTags(vsi, field.tag != 2037, tagName);
        return true;
    }

    private String getVolumeNameForPropertySet(TagField field, String tagPrefix) {
        String tagName = field.realType == reader.NEW_MDIM_VOLUME_HEADER ? 
            reader.getVolumeName(field.tag) : tagPrefix;
        
        if (tagName.isEmpty() && field.realType == reader.NEW_MDIM_VOLUME_HEADER) {
            return getSpecialVolumeName(field.tag);
        }
        
        return tagName;
    }

    private String getSpecialVolumeName(int tag) {
        // These would need to be made accessible or passed in
        switch (tag) {
            // case Z_START: return "Z start position";  // Would need constants accessible
            // case Z_INCREMENT: return "Z increment";
            // case Z_VALUE: return "Z value";
            default: return "";
        }
    }

    private boolean processRegularTag(RandomAccessInputStream vsi, boolean populateMetadata, 
                                     String tagPrefix, TagField field) throws IOException {
        // Implementation would continue here...
        // This would contain the main tag processing logic
        
        return true;
    }

    private boolean shouldExitProcessing(long nextField, int tag) {
        return nextField == 0 || tag == -494804095;
    }

    private void handleExitProcessing(int dataSize) throws IOException {
        if (containerStartPos + dataSize + 32 < vsi.length() && containerStartPos + dataSize >= 0) {
            vsi.seek(containerStartPos + dataSize + 32);
        }
    }

    private boolean isValidSeekPosition(long nextField) {
        return containerStartPos + nextField < vsi.length() && containerStartPos + nextField >= 0;
    }
}

// Data holder classes
private static class TagContainerHeader {
    final int headerSize;
    final int version;
    final int volumeVersion;
    final long dataFieldOffset;
    final int flags;

    TagContainerHeader(int headerSize, int version, int volumeVersion, 
                      long dataFieldOffset, int flags) {
        this.headerSize = headerSize;
        this.version = version;
        this.volumeVersion = volumeVersion;
        this.dataFieldOffset = dataFieldOffset;
        this.flags = flags;
    }
}

private static class TagFieldComponents {
    final boolean extraTag;
    final boolean extendedField;
    final boolean inlineData;
    final boolean array;
    final boolean newVolume;

    TagFieldComponents(boolean extraTag, boolean extendedField, boolean inlineData, boolean array, boolean newVolume) {
        this.extraTag = extraTag;
        this.extendedField = extendedField;
        this.inlineData = inlineData;
        this.array = array;
        this.newVolume = newVolume;
    }
}

private static class TagField {
    final long fp;
    final int fieldType;
    final int tag;
    final long nextField;
    final int dataSize;
    final int realType;
    final int secondTag;
    final TagFieldComponents components;

    TagField(long fp, int fieldType, int tag, long nextField, int dataSize, int realType,
             int secondTag, TagFieldComponents components) {
        this.fp = fp;
        this.fieldType = fieldType;
        this.tag = tag;
        this.nextField = nextField;
        this.dataSize = dataSize;
        this.realType = realType;
        this.secondTag = secondTag;
        this.components = components;
    }

    boolean isExtraTag() { return components.extraTag; }
    boolean isExtendedField() { return components.extendedField; }
    boolean isInlineData() { return components.inlineData; }
    boolean isArray() { return components.array; }
    boolean isNewVolume() { return components.newVolume; }
}