public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
    if (moduleFileMap.isEmpty()) {
        loadAiddlPath();
    }

    String separator = determinePathSeparator();
    String resolvedFilename = resolveFilePath(filename, separator);

    if (resolvedFilename == null) {
        logParsedFiles();
        throw new FileNotFoundException("Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")");
    }

    parsedFiles.add(resolvedFilename);
    if (verbose) {
        System.out.println("Parsing: " + resolvedFilename);
    }

    return parseFileContent(resolvedFilename, db, freg);
}

private static String determinePathSeparator() {
    String os = System.getProperty("os.name").toLowerCase();
    return os.contains("win") ? ";" : ":";
}

private static String resolveFilePath(String filename, String separator) {
    File file = new File(filename);
    if (file.exists()) {
        return filename;
    }

    List<String> searchPaths = new ArrayList<>();
    searchPaths.add(currentFolder);

    String aiddlPath = System.getenv("AIDDL_PATH");
    if (aiddlPath != null) {
        searchPaths.addAll(Arrays.asList(aiddlPath.split(separator)));
    }

    for (String path : searchPaths) {
        file = new File(path + "/" + filename);
        if (file.exists()) {
            return file.getAbsolutePath();
        }
    }

    return null;
}

private static void logParsedFiles() {
    for (String fname : parsedFiles) {
        System.err.println(fname);
    }
}

private static Term parseFileContent(String filename, Container db, FunctionRegistry freg) {
    try (Scanner scanner = new Scanner(new File(filename))) {
        scanner.useDelimiter("\\Z");
        String content = scanner.next();

        String prevFolder = currentFolder;
        currentFolder = new File(filename).getParent();

        InputStream inStream = new ByteArrayInputStream(content.getBytes());
        AIDDLParser aiddlParser = new AIDDLParser(inStream);

        Term moduleName = aiddlParser.DomainDefinition(db, freg);

        updateParserMaps(moduleName, filename);

        if (open) {
            throw new ParseException("Unclosed expression in: " + filename);
        }

        currentFolder = prevFolder;
        return moduleName;
    } catch (ParseException e) {
        handleParseException(filename, e);
    } catch (FileNotFoundException e) {
        handleFileNotFoundException(e);
    }
    return null;
}

private static void updateParserMaps(Term moduleName, String filename) {
    File file = new File(filename);
    Parser.modulePathMap.put(moduleName, file.getParent() + "/");
    Parser.moduleFileMap.put(moduleName, file.getAbsolutePath());
    Parser.pathModuleMap.put(filename, moduleName);
}

private static void handleParseException(String filename, ParseException e) {
    System.err.println("In file " + filename);
    e.printStackTrace();
    System.exit(1);
}

private static void handleFileNotFoundException(FileNotFoundException e) {
    e.printStackTrace();
    System.exit(1);
}