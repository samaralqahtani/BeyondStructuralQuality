private void readTags(RandomAccessInputStream vsi, boolean populateMetadata, String tagPrefix) {
  try {
    // read the VSI header
    long fp = vsi.getFilePointer();
    if (fp + 24 >= vsi.length()) {
      return;
    }
    LOGGER.debug("reading tag container data from {}", vsi.getFilePointer());
    int headerSize = vsi.readShort(); // should always be 24
    int version = vsi.readShort(); // always 21321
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
      return;
    }

    vsi.seek(fp + dataFieldOffset);
    if (vsi.getFilePointer() >= vsi.length()) {
      return;
    }

    LOGGER.debug("parsing {} tags from {}", tagCount, vsi.getFilePointer());

    if (tagCount > vsi.length()) {
      return;
    }

    for (int i=0; i<tagCount; i++) {
      if (vsi.getFilePointer() + 16 >= vsi.length()) {
        break;
      }

      // read the data field

      int fieldType = vsi.readInt();
      int tag = vsi.readInt();
      long nextField = vsi.readInt() & 0xffffffffL;
      int dataSize = vsi.readInt();
      String storedValue = null;

      LOGGER.debug("  tag #{}: fieldType={}, tag={}, nextField={}, dataSize={}",
        new Object[] {i, fieldType, tag, nextField, dataSize});

      boolean extraTag = ((fieldType & 0x8000000) >> 27) == 1;
      boolean extendedField = ((fieldType & 0x10000000) >> 28) == 1;
      boolean inlineData = ((fieldType & 0x40000000) >> 30) == 1;
      boolean array = (!inlineData && !extendedField) &&
        ((fieldType & 0x20000000) >> 29) == 1;
      boolean newVolume = ((fieldType & 0x80000000) >> 31) == 1;

      int realType = fieldType & 0xffffff;
      int secondTag = -1;

      if (extraTag) {
        secondTag = vsi.readInt();
      }
      LOGGER.debug("  inlineData = {}", inlineData);
      LOGGER.debug("  extraTag = {}", extraTag);
      LOGGER.debug("  extendedField = {}", extendedField);
      LOGGER.debug("  realType = {}", realType);

      if (tag < 0) {
        if (!inlineData && dataSize + vsi.getFilePointer() < vsi.length()) {
          vsi.skipBytes(dataSize);
        }
        return;
      }

      if (tag == EXTERNAL_FILE_PROPERTIES && previousTag == IMAGE_FRAME_VOLUME) {
        metadataIndex++;
      }
      else if (tag == DOCUMENT_PROPERTIES || tag == SLIDE_PROPERTIES) {
        metadataIndex = -1;
      }

      previousTag = tag;

      while (metadataIndex >= pyramids.size()) {
        pyramids.add(new Pyramid());
      }

      if (extendedField && realType == NEW_VOLUME_HEADER) {
        if (tag == DIMENSION_DESCRIPTION_VOLUME) {
          dimensionTag = secondTag;
          inDimensionProperties = true;
        }
        long endPointer = vsi.getFilePointer() + dataSize;
        while (vsi.getFilePointer() < endPointer &&
          vsi.getFilePointer() < vsi.length())
        {
          long start = vsi.getFilePointer();
          readTags(vsi, populateMetadata || inDimensionProperties, getVolumeName(tag));
          long end = vsi.getFilePointer();
          if (start >= end) {
            break;
          }
        }
        if (tag == DIMENSION_DESCRIPTION_VOLUME) {
          inDimensionProperties = false;
          foundChannelTag = false;
        }
      }
      else if (extendedField && (realType == PROPERTY_SET_VOLUME ||
        realType == NEW_MDIM_VOLUME_HEADER))
      {
        long start = vsi.getFilePointer();
        String tagName = realType == NEW_MDIM_VOLUME_HEADER ?
          getVolumeName(tag) : tagPrefix;
        if (tagName.isEmpty() && realType == NEW_MDIM_VOLUME_HEADER) {
          switch (tag) {
            case Z_START:
              tagName = "Z start position";
              break;
            case Z_INCREMENT:
              tagName = "Z increment";
              break;
            case Z_VALUE:
              tagName = "Z value";
              break;
          }
        }
        readTags(vsi, tag != 2037, tagName);
      }
      else {
        String tagName = getTagName(tag);
        String value = inlineData ? String.valueOf(dataSize) : " ";

        Pyramid pyramid =
          metadataIndex < 0 ? null : pyramids.get(metadataIndex);

        if (!inlineData && dataSize > 0) {
          switch (realType) {
            case CHAR:
            case UCHAR:
              value = String.valueOf(vsi.read());
              break;
            case SHORT:
            case USHORT:
              value = String.valueOf(vsi.readShort());
              break;
            case INT:
            case UINT:
            case DWORD:
            case FIELD_TYPE:
            case MEM_MODEL:
            case COLOR_SPACE:
              int intValue = vsi.readInt();
              value = String.valueOf(intValue);
              break;
            case LONG:
            case ULONG:
            case TIMESTAMP:
              long longValue = vsi.readLong();
              value = String.valueOf(longValue);
              break;
            case FLOAT:
              value = String.valueOf(vsi.readFloat());
              break;
            case DOUBLE:
            case DATE:
              value = String.valueOf(vsi.readDouble());
              break;
            case BOOLEAN:
              value = Boolean.valueOf(vsi.readBoolean()).toString();
              break;
            case TCHAR:
            case UNICODE_TCHAR:
              value = vsi.readString(dataSize);
              value = DataTools.stripString(value);

              if (tag == CHANNEL_NAME) {
                if (pyramid != null) {
                  pyramid.channelNames.add(value);
                }
              }
              else if (tag == STACK_NAME && !value.equals("0")) {
                if (pyramid != null && pyramid.name == null) {
                  pyramid.name = value;
                }
              }
              break;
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
              int nIntValues = dataSize / 4;
              int[] intValues = new int[nIntValues];
              StringBuilder sb = new StringBuilder();
              if (nIntValues > 1) {
                sb.append("(");
              }
              for (int v=0; v<nIntValues; v++) {
                intValues[v] = vsi.readInt();
                sb.append(intValues[v]);
                if (v < nIntValues - 1) {
                  sb.append(", ");
                }
              }
              if (nIntValues > 1) {
                sb.append(")");
              }
              value = sb.toString();

              if (tag == IMAGE_BOUNDARY) {
                if (pyramid != null && pyramid.width == null) {
                  pyramid.width = intValues[2];
                  pyramid.height = intValues[3];
                }
              }
              else if (tag == TILE_ORIGIN) {
                if (pyramid != null) {
                  pyramid.tileOriginX = intValues[0];
                  pyramid.tileOriginY = intValues[1];
                }
              }
              break;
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
              int nDoubleValues = dataSize / 8;
              double[] doubleValues = new double[nDoubleValues];
              sb = new StringBuilder();
              if (nDoubleValues > 1) {
                sb.append("(");
              }
              for (int v=0; v<nDoubleValues; v++) {
                doubleValues[v] = vsi.readDouble();
                sb.append(doubleValues[v]);
                if (v < nDoubleValues - 1) {
                  sb.append(", ");
                }
              }
              if (nDoubleValues > 1) {
                sb.append(')');
              }
              value = sb.toString();

              if (tag == RWC_FRAME_SCALE) {
                if (pyramid != null && pyramid.physicalSizeX == null) {
                  pyramid.physicalSizeX = doubleValues[0];
                  pyramid.physicalSizeY = doubleValues[1];
                }
              }
              else if (tag == RWC_FRAME_ORIGIN) {
                if (pyramid != null && pyramid.originX == null) {
                  pyramid.originX = doubleValues[0];
                  pyramid.originY = doubleValues[1];
                }
              }
              else if (tag == VALUE
                && "Calibration Function ".equals(tagPrefix)
                && realType == DOUBLE_2
                && nDoubleValues >= 4
                && (nDoubleValues % 2) == 0)
              {
                // Tag 20051 (CALIBRATION) sub-volumes carry a piecewise-
                // linear lookup table mapping a raw axis (e.g. uint16
                // pixel value) to a calibrated axis (e.g. Z position in
                // micrometres for DSX EFI height maps, or intensity in
                // counts for deconvolved fluorescence images). The LUT
                // is stored as (raw, calibrated) DOUBLE_2 pairs and is
                // linear, so a single (slope, origin) suffices to
                // reconstruct the mapping. Surface those summary values
                // as named metadata so downstream tools can convert
                // pixel values to calibrated units without reparsing
                // the full table from a long string.
                int nPairs = nDoubleValues / 2;
                double rawFirst = doubleValues[0];
                double calFirst = doubleValues[1];
                double rawLast  = doubleValues[2 * (nPairs - 1)];
                double calLast  = doubleValues[2 * (nPairs - 1) + 1];
                double dRaw = rawLast - rawFirst;
                if (Math.abs(dRaw) > Constants.EPSILON) {
                  double slope = (calLast - calFirst) / dRaw;
                  addGlobalMeta("Calibration Function Slope", slope);
                  addGlobalMeta("Calibration Function Origin", calFirst);
                  addGlobalMeta("Calibration Function Final", calLast);
                  addGlobalMeta("Calibration Function NPoints", nPairs);
                }
              }
              break;
            case RGB:
              int red = vsi.read();
              int green = vsi.read();
              int blue = vsi.read();
              value = "red = " + red + ", green = " + green + ", blue = " + blue;
              break;
            case BGR:
              blue = vsi.read();
              green = vsi.read();
              red = vsi.read();
              value = "red = " + red + ", green = " + green + ", blue = " + blue;
              break;
          }
        }

        if (metadataIndex >= 0) {
          try {
            if (tag == STACK_TYPE) {
              value = getStackType(value);
            }
            else if (tag == DEVICE_SUBTYPE) {
              value = getDeviceSubtype(value);
              pyramid.deviceTypes.add(value);
            }
            else if (tag == DEVICE_ID) {
              pyramid.deviceIDs.add(value);
            }
            else if (tag == DEVICE_NAME) {
              pyramid.deviceNames.add(value);
            }
            else if (tag == DEVICE_MANUFACTURER) {
              pyramid.deviceManufacturers.add(value);
            }
            else if (tag == EXPOSURE_TIME && tagPrefix.length() == 0) {
              pyramid.exposureTimes.add(Long.parseLong(value));
            }
            else if (tag == EXPOSURE_TIME) {
              pyramid.defaultExposureTime = Long.parseLong(value);
              pyramid.otherExposureTimes.add(pyramid.defaultExposureTime);
            }
            else if (tag == CREATION_TIME && pyramid.acquisitionTime == null) {
              pyramid.acquisitionTime = Long.parseLong(value);
            }
            else if (tag == REFRACTIVE_INDEX) {
              pyramid.refractiveIndex = DataTools.parseDouble(value);
            }
            else if (tag == OBJECTIVE_MAG) {
              pyramid.magnification = DataTools.parseDouble(value);
            }
            else if (tag == NUMERICAL_APERTURE) {
              pyramid.numericalAperture = DataTools.parseDouble(value);
            }
            else if (tag == WORKING_DISTANCE) {
              pyramid.workingDistance = DataTools.parseDouble(value);
            }
            else if (tag == OBJECTIVE_NAME) {
              pyramid.objectiveNames.add(value);
            }
            else if (tag == OBJECTIVE_TYPE) {
              pyramid.objectiveTypes.add(Integer.parseInt(value));
            }
            else if (tag == BIT_DEPTH) {
              pyramid.bitDepth = Integer.parseInt(value);
            }
            else if (tag == X_BINNING) {
              pyramid.binningX = Integer.parseInt(value);
            }
            else if (tag == Y_BINNING) {
              pyramid.binningY = Integer.parseInt(value);
            }
            else if (tag == CAMERA_GAIN) {
              pyramid.gain = DataTools.parseDouble(value);
            }
            else if (tag == CAMERA_OFFSET) {
              pyramid.offset = DataTools.parseDouble(value);
            }
            else if (tag == RED_GAIN) {
              pyramid.redGain = DataTools.parseDouble(value);
            }
            else if (tag == GREEN_GAIN) {
              pyramid.greenGain = DataTools.parseDouble(value);
            }
            else if (tag == BLUE_GAIN) {
              pyramid.blueGain = DataTools.parseDouble(value);
            }
            else if (tag == RED_OFFSET) {
              pyramid.redOffset = DataTools.parseDouble(value);
            }
            else if (tag == GREEN_OFFSET) {
              pyramid.greenOffset = DataTools.parseDouble(value);
            }
            else if (tag == BLUE_OFFSET) {
              pyramid.blueOffset = DataTools.parseDouble(value);
            }
            else if (tag == DEFAULT_BACKGROUND_COLOR) {
              pyramid.fillColor = Byte.parseByte(value);
            }
            else if (tag == VALUE) {
              if (tagPrefix.equals("Channel Wavelength ")) {
                pyramid.channelWavelengths.add(DataTools.parseDouble(value));
              }
              else if (tagPrefix.startsWith("Objective Working Distance")) {
                pyramid.workingDistance = DataTools.parseDouble(value);
              }
              else if (tagPrefix.equals("Z start position")) {
                pyramid.zStart = DataTools.parseDouble(value);
              }
              else if (tagPrefix.equals("Z increment")) {
                pyramid.zIncrement = DataTools.parseDouble(value);
              }
              else if (tagPrefix.equals("Z value")) {
                pyramid.zValues.add(DataTools.parseDouble(value));
              }
              else if (tagPrefix.equals("Timestamp ")) {
                pyramid.tValues.add(DataTools.parseDouble(value));
              }
            }
          }
          catch (NumberFormatException e) {
            LOGGER.debug("Could not parse tag " + tag, e);
          }
        }

        if (tag == DOCUMENT_TIME || tag == CREATION_TIME) {
          value = DateTools.convertDate(
            Long.parseLong(value) * 1000, DateTools.UNIX);
        }

        if (tag == HAS_EXTERNAL_FILE) {
          expectETS = Integer.parseInt(value) == 1;
        }

        if (tagName != null && populateMetadata) {
          if (metadataIndex >= 0) {
            addMetaList(tagPrefix + tagName, value,
              pyramids.get(metadataIndex).originalMetadata);
          }
          else if (tag != VALUE || tagPrefix.length() > 0) {
            addGlobalMetaList(tagPrefix + tagName, value);
          }
          if ("Channel Wavelength Value".equals(tagPrefix + tagName)) {
            channelCount++;
          }
          else if ("Z valueValue".equals(tagPrefix + tagName)) {
            zCount++;
          }
        }
        storedValue = value;
      }

      if (inDimensionProperties) {
        Pyramid p = pyramids.get(metadataIndex);
        if (tag == Z_START && !p.dimensionOrdering.containsValue(dimensionTag)) {
          p.dimensionOrdering.put("Z", dimensionTag);
        }
        else if ((tag == TIME_START || tag == DIMENSION_VALUE_ID) &&
          !p.dimensionOrdering.containsValue(dimensionTag))
        {
          p.dimensionOrdering.put("T", dimensionTag);
        }
        else if (tag == LAMBDA_START &&
          !p.dimensionOrdering.containsValue(dimensionTag))
        {
          p.dimensionOrdering.put("L", dimensionTag);
        }
        else if (tag == CHANNEL_PROPERTIES && foundChannelTag &&
          !p.dimensionOrdering.containsValue(dimensionTag))
        {
          p.dimensionOrdering.put("C", dimensionTag);
        }
        else if (tag == CHANNEL_PROPERTIES) {
          foundChannelTag = true;
        }
        else if (tag == DIMENSION_MEANING && storedValue != null) {
          int dimension = -1;
          try {
            dimension = Integer.parseInt(storedValue);
          }
          catch (NumberFormatException e) { }
          switch (dimension) {
            case Z:
              p.dimensionOrdering.put("Z", dimensionTag);
              break;
            case T:
              p.dimensionOrdering.put("T", dimensionTag);
              break;
            case LAMBDA:
              p.dimensionOrdering.put("L", dimensionTag);
              break;
            case C:
              p.dimensionOrdering.put("C", dimensionTag);
              break;
            case PHASE:
              p.dimensionOrdering.put("P", dimensionTag);
              break;
            default:
              throw new FormatException("Invalid dimension: " + dimension);
          }
        }
      }

      if (nextField == 0 || tag == -494804095) {
        if (fp + dataSize + 32 < vsi.length() && fp + dataSize >= 0) {
          vsi.seek(fp + dataSize + 32);
        }
        return;
      }

      if (fp + nextField < vsi.length() && fp + nextField >= 0) {
        vsi.seek(fp + nextField);
      }
      else break;
    }
  }
  catch (Exception e) {
    LOGGER.debug("Failed to read all tags", e);
  }
}