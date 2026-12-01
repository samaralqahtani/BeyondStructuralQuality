public static Term parseFileInternal(String filename, Container db, FunctionRegistry freg) {
	if (moduleFileMap.isEmpty()) {
		loadAiddlPath();
	}

	String resolvedFilename = filename;
	try {
		File file = resolveFile(filename);
		resolvedFilename = file.getPath();

		parsedFiles.add(resolvedFilename);
		logParsing(resolvedFilename);

		return parseFile(file, resolvedFilename, db, freg);
	} catch (ParseException e) {
		System.err.println("In file " + resolvedFilename);
		e.printStackTrace();
		System.exit(1);
	} catch (FileNotFoundException e) {
		e.printStackTrace();
		System.exit(1);
	}

	return null;
}

private static File resolveFile(String filename) throws FileNotFoundException {
	File file = new File(filename);
	if (file.exists()) {
		return file;
	}

	file = findFileOnSearchPath(filename);
	if (file != null) {
		return file;
	}

	parsedFiles.forEach(System.err::println);
	throw new FileNotFoundException(
			"Could not find " + filename
					+ " locally or in AIDDL_PATH ("
					+ System.getenv("AIDDL_PATH") + ")");
}

private static File findFileOnSearchPath(String filename) {
	String aiddlPath = System.getenv().getOrDefault("AIDDL_PATH", "");
	String searchPath = String.valueOf(currentFolder)
			+ File.pathSeparator
			+ aiddlPath;

	for (String folder : searchPath.split(File.pathSeparator)) {
		File candidate = new File(folder + "/" + filename);
		if (candidate.exists()) {
			return candidate;
		}
	}
	return null;
}

private static void logParsing(String filename) {
	if (verbose) {
		System.out.println("Parsing: " + filename);
	}
}

private static Term parseFile(
		File file,
		String filename,
		Container db,
		FunctionRegistry freg) throws FileNotFoundException, ParseException {

	String content = readFile(file);
	String previousFolder = currentFolder;
	currentFolder = file.getParent();

	try {
		AIDDLParser parser = new AIDDLParser(
				new ByteArrayInputStream(content.getBytes()));
		Term moduleName = parser.DomainDefinition(db, freg);

		registerModule(moduleName, file, filename);
		ensureExpressionClosed(file);

		return moduleName;
	} finally {
		currentFolder = previousFolder;
	}
}

private static String readFile(File file) throws FileNotFoundException {
	try (Scanner scanner = new Scanner(file)) {
		scanner.useDelimiter("\\Z");
		return scanner.next();
	}
}

private static void registerModule(Term moduleName, File file, String filename) {
	File absoluteFile = file.getAbsoluteFile();
	modulePathMap.put(moduleName, absoluteFile.getParent() + "/");
	moduleFileMap.put(moduleName, absoluteFile.getAbsolutePath());
	pathModuleMap.put(filename, moduleName);
}

private static void ensureExpressionClosed(File file) throws ParseException {
	if (open) {
		throw new ParseException("Unclosed expression in: " + file);
	}
}