public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
	initializeModulePaths();

	String resolvedFilename = filename;
	try {
		File file = resolveFile(filename);
		resolvedFilename = file.getPath();

		parsedFiles.add(resolvedFilename);
		logParsing(resolvedFilename);

		return parseResolvedFile(file, resolvedFilename, db, freg);
	} catch (ParseException e) {
		reportParseFailure(resolvedFilename, e);
	} catch (FileNotFoundException e) {
		reportFileFailure(e);
	}
	return null;
}

private static void initializeModulePaths() {
	if (moduleFileMap.isEmpty()) {
		loadAiddlPath();
	}
}

private static File resolveFile(String filename) throws FileNotFoundException {
	File localFile = new File(filename);
	if (localFile.exists()) {
		return localFile;
	}

	File searchPathFile = findOnSearchPath(filename);
	if (searchPathFile != null) {
		return searchPathFile;
	}

	printParsedFiles();
	throw new FileNotFoundException(createFileNotFoundMessage(filename));
}

private static File findOnSearchPath(String filename) {
	for (String folder : getSearchFolders()) {
		File candidate = new File(folder, filename);
		if (candidate.exists()) {
			return candidate;
		}
	}
	return null;
}

private static List<String> getSearchFolders() {
	List<String> folders = new ArrayList<>();
	folders.add(currentFolder);

	String aiddlPath = System.getenv("AIDDL_PATH");
	if (aiddlPath != null) {
		Collections.addAll(folders, aiddlPath.split(File.pathSeparator));
	}
	return folders;
}

private static void printParsedFiles() {
	for (String parsedFile : parsedFiles) {
		System.err.println(parsedFile);
	}
}

private static String createFileNotFoundMessage(String filename) {
	return "Could not find " + filename
			+ " locally or in AIDDL_PATH ("
			+ System.getenv("AIDDL_PATH") + ")";
}

private static void logParsing(String filename) {
	if (verbose) {
		System.out.println("Parsing: " + filename);
	}
}

private static Term parseResolvedFile(
		File file,
		String resolvedFilename,
		Container db,
		FunctionRegistry freg)
		throws FileNotFoundException, ParseException {

	String previousFolder = currentFolder;
	currentFolder = file.getParent();

	try {
		Term moduleName = createParser(file).DomainDefinition(db, freg);
		registerModule(moduleName, file, resolvedFilename);
		validateClosedExpression(file);
		return moduleName;
	} finally {
		currentFolder = previousFolder;
	}
}

private static AIDDLParser createParser(File file) throws FileNotFoundException {
	String content = readFileContent(file);
	InputStream input = new ByteArrayInputStream(content.getBytes());
	return new AIDDLParser(input);
}

private static String readFileContent(File file) throws FileNotFoundException {
	try (Scanner scanner = new Scanner(file)) {
		scanner.useDelimiter("\\Z");
		return scanner.next();
	}
}

private static void registerModule(
		Term moduleName,
		File file,
		String resolvedFilename) {

	File absoluteFile = file.getAbsoluteFile();
	modulePathMap.put(moduleName, absoluteFile.getParent() + "/");
	moduleFileMap.put(moduleName, absoluteFile.getAbsolutePath());
	pathModuleMap.put(resolvedFilename, moduleName);
}

private static void validateClosedExpression(File file) throws ParseException {
	if (open) {
		throw new ParseException("Unclosed expression in: " + file);
	}
}

private static void reportParseFailure(String filename, ParseException exception) {
	System.err.println("In file " + filename);
	exception.printStackTrace();
	System.exit(1);
}

private static void reportFileFailure(FileNotFoundException exception) {
	exception.printStackTrace();
	System.exit(1);
}