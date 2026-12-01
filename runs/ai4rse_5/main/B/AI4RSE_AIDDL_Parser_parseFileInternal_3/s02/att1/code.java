private static File resolveFile(String filename) throws FileNotFoundException {
	File file = new File(filename);
	if (file.exists()) {
		return file;
	}

	List<String> searchPaths = new ArrayList<>();
	searchPaths.add(currentFolder);

	String aiddlPath = System.getenv("AIDDL_PATH");
	if (aiddlPath != null) {
		Collections.addAll(searchPaths, aiddlPath.split(File.pathSeparator));
	}

	for (String path : searchPaths) {
		file = new File(path + "/" + filename);
		if (file.exists()) {
			return file;
		}
	}

	for (String parsedFile : parsedFiles) {
		System.err.println(parsedFile);
	}

	throw new FileNotFoundException(
			"Could not find " + filename
			+ " locally or in AIDDL_PATH (" + aiddlPath + ")");
}

private static String readFile(File file) throws FileNotFoundException {
	try (Scanner scanner = new Scanner(file)) {
		scanner.useDelimiter("\\Z");
		return scanner.next();
	}
}

private static void logParsing(String filename) {
	if (verbose) {
		System.out.println("Parsing: " + filename);
	}
}

private static void registerModule(Term moduleName, File file, String filename) {
	File absoluteFile = file.getAbsoluteFile();
	modulePathMap.put(moduleName, absoluteFile.getParent() + "/");
	moduleFileMap.put(moduleName, absoluteFile.getPath());
	pathModuleMap.put(filename, moduleName);
}

public static Term parseFileInternal(
		String filename,
		Container db,
		FunctionRegistry freg) {
	if (moduleFileMap.isEmpty()) {
		loadAiddlPath();
	}

	try {
		File file = resolveFile(filename);
		filename = file.getPath();

		parsedFiles.add(filename);
		logParsing(filename);

		String content = readFile(file);
		String previousFolder = currentFolder;
		currentFolder = file.getParent();

		try {
			InputStream input =
					new ByteArrayInputStream(content.getBytes());
			AIDDLParser parser = new AIDDLParser(input);
			Term moduleName = parser.DomainDefinition(db, freg);

			registerModule(moduleName, file, filename);

			if (open) {
				throw new ParseException(
						"Unclosed expression in: " + file);
			}

			return moduleName;
		} finally {
			currentFolder = previousFolder;
		}
	} catch (ParseException e) {
		System.err.println("In file " + filename);
		e.printStackTrace();
		System.exit(1);
	} catch (FileNotFoundException e) {
		e.printStackTrace();
		System.exit(1);
	}

	return null;
}