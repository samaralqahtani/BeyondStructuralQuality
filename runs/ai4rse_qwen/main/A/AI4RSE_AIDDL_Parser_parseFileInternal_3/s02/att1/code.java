public static Term parseFileInternal( String filename, Container db, FunctionRegistry freg  )  {
		if ( moduleFileMap.isEmpty() ) {
			loadAiddlPath();
		}
		
		String sep = getSeparator();
		
		try {
			String resolvedFilename = resolveFilePath(filename, sep);
			File file = new File(resolvedFilename);
			
			if ( !file.exists() ) {
				handleFileNotFound(filename);
				return null;
			}
			
			return processFile(file, db, freg);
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

	private static String getSeparator() {
		String OS = System.getProperty("os.name");
		return OS.toLowerCase().contains("win") ? ";" : ":";
	}

	private static String resolveFilePath(String filename, String sep) {
		File file = new File(filename);
		if (file.exists()) {
			return filename;
		}
		
		List<String> paths = buildSearchPaths(sep);
		for (String path : paths) {
			File candidate = new File(path + "/" + filename);
			if (candidate.exists()) {
				return path + "/" + filename;
			}
		}
		return filename;
	}

	private static List<String> buildSearchPaths(String sep) {
		List<String> paths = new ArrayList<>();
		paths.add(currentFolder);
		
		String aiddlPathStr = System.getenv("AIDDL_PATH");
		if (aiddlPathStr != null) {
			for (String s : aiddlPathStr.split(sep)) {
				paths.add(s);
			}
		}
		return paths;
	}

	private static void handleFileNotFound(String filename) throws FileNotFoundException {
		for (String fname : parsedFiles) {
			System.err.println(fname);
		}
		throw new FileNotFoundException("Could not find " + filename + " locally or in AIDDL_PATH (" + System.getenv("AIDDL_PATH") + ")");
	}

	private static Term processFile(File file, Container db, FunctionRegistry freg) throws FileNotFoundException, ParseException {
		parsedFiles.add(file.getAbsolutePath());
		if (verbose) {
			System.out.println("Parsing: " + file.getAbsolutePath());
		}
		
		String content = readFileContent(file);
		String prevFolder = currentFolder;
		currentFolder = file.getParent();
		
		try {
			InputStream inStream = new ByteArrayInputStream(content.getBytes());
			AIDDLParser aiddlParser = new AIDDLParser(inStream);
			
			Term moduleName = aiddlParser.DomainDefinition(db, freg);
			
			Parser.modulePathMap.put(moduleName, file.getAbsoluteFile().getParent() + "/");
			Parser.moduleFileMap.put(moduleName, file.getAbsolutePath());
			Parser.pathModuleMap.put(file.getAbsolutePath(), moduleName);
			
			if (open) {
				throw new ParseException("Unclosed expression in: " + file);
			}
			
			return moduleName;
		} finally {
			currentFolder = prevFolder;
		}
	}

	private static String readFileContent(File file) throws FileNotFoundException {
		Scanner scanner = new Scanner(file);
		try {
			scanner.useDelimiter("\\Z");
			return scanner.next();
		} finally {
			scanner.close();
		}
	}