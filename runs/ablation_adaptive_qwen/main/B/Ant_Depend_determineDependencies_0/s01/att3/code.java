private void determineDependencies() throws IOException {
    initializeDependencyMaps();
    
    Hashtable dependencyMap = loadDependencyCache();
    
    processClassFiles(dependencyMap);
    
    processClasspathDependencies(dependencyMap);
    
    saveDependencyCache(dependencyMap);
}

private void initializeDependencyMaps() {
    affectedClassMap = new Hashtable();
    classFileInfoMap = new Hashtable();
}

private Hashtable loadDependencyCache() throws IOException {
    Hashtable dependencyMap = new Hashtable();
    
    if (cache != null) {
        File cacheFile = new File(cache, CACHE_FILE_NAME);
        if (cacheFile.exists()) {
            dependencyMap = readCachedDependencies(cacheFile);
        }
    }
    
    return dependencyMap;
}

private void processClassFiles(Hashtable dependencyMap) throws IOException {
    boolean cacheDirty = false;
    File cacheFile = (cache != null) ? new File(cache, CACHE_FILE_NAME) : null;
    long cacheLastModified = (cacheFile != null && cacheFile.exists()) ? 
        cacheFile.lastModified() : Long.MAX_VALUE;
    
    Vector classFiles = getClassFiles(destPath);
    for (Enumeration classfileEnum = classFiles.elements(); 
         classfileEnum.hasMoreElements();) {
        ClassFileInfo info = (ClassFileInfo) classfileEnum.nextElement();
        log("Adding class info for " + info.className, Project.MSG_DEBUG);
        classFileInfoMap.put(info.className, info);

        Vector dependencyList = getDependencyList(info, dependencyMap, 
            cacheLastModified, cacheFile);
        
        if (dependencyList == null) {
            dependencyList = analyzeClassDependencies(info);
            cacheDirty = true;
            dependencyMap.put(info.className, dependencyList);
        }

        updateAffectedClasses(info, dependencyList);
    }
}

private Vector getDependencyList(ClassFileInfo info, Hashtable dependencyMap, 
        long cacheLastModified, File cacheFile) {
    if (cache == null) {
        return null;
    }
    
    boolean cacheFileExists = (cacheFile != null && cacheFile.exists());
    if (cacheFileExists && cacheLastModified > info.absoluteFile.lastModified()) {
        return (Vector) dependencyMap.get(info.className);
    }
    
    return null;
}

private Vector analyzeClassDependencies(ClassFileInfo info) throws IOException {
    DependencyAnalyzer analyzer = new AntAnalyzer();
    analyzer.addRootClass(info.className);
    analyzer.addClassPath(destPath);
    analyzer.setClosure(false);
    
    Vector dependencyList = new Vector();
    for (Enumeration depEnum = analyzer.getClassDependencies(); 
         depEnum.hasMoreElements();) {
        Object dependency = depEnum.nextElement();
        dependencyList.addElement(dependency);
        log("Class " + info.className + " depends on " + dependency,
            Project.MSG_DEBUG);
    }
    
    return dependencyList;
}

private void updateAffectedClasses(ClassFileInfo info, Vector dependencyList) {
    for (Enumeration depEnum = dependencyList.elements(); 
         depEnum.hasMoreElements();) {
        String dependentClass = (String) depEnum.nextElement();

        Hashtable affectedClasses = (Hashtable) affectedClassMap.get(dependentClass);
        if (affectedClasses == null) {
            affectedClasses = new Hashtable();
            affectedClassMap.put(dependentClass, affectedClasses);
        }

        affectedClasses.put(info.className, info);
        log(dependentClass + " affects " + info.className, Project.MSG_DEBUG);
    }
}

private void processClasspathDependencies(Hashtable dependencyMap) throws IOException {
    classpathDependencies = null;
    Path checkPath = getCheckClassPath();
    
    if (checkPath == null) {
        log("No classpath to check", Project.MSG_DEBUG);
        return;
    }

    classpathDependencies = new Hashtable();
    AntClassLoader loader = null;
    
    try {
        loader = getProject().createClassLoader(checkPath);
        Hashtable classpathFileCache = new Hashtable();
        Object nullFileMarker = new Object();
        
        processDependenciesForClasspath(dependencyMap, loader, 
            classpathFileCache, nullFileMarker);
            
    } finally {
        if (loader != null) {
            loader.cleanup();
        }
    }
}

private void processDependenciesForClasspath(Hashtable dependencyMap, 
        AntClassLoader loader, Hashtable classpathFileCache, Object nullFileMarker) 
        throws IOException {
    
    for (Enumeration e = dependencyMap.keys(); e.hasMoreElements();) {
        String className = (String) e.nextElement();
        log("Determining classpath dependencies for " + className,
            Project.MSG_DEBUG);
            
        Vector dependencyList = (Vector) dependencyMap.get(className);
        Hashtable dependencies = new Hashtable();
        classpathDependencies.put(className, dependencies);
        
        processEachDependency(className, dependencyList, loader, 
            classpathFileCache, nullFileMarker, dependencies);
    }
}

private void processEachDependency(String className, Vector dependencyList, 
        AntClassLoader loader, Hashtable classpathFileCache, Object nullFileMarker, 
        Hashtable dependencies) throws IOException {
    
    for (Enumeration e2 = dependencyList.elements(); e2.hasMoreElements();) {
        String dependency = (String) e2.nextElement();
        log("Looking for " + dependency, Project.MSG_DEBUG);
        
        Object classpathFileObject = getClasspathFileObject(dependency, loader, 
            classpathFileCache, nullFileMarker);
            
        if (classpathFileObject != nullFileMarker) {
            File jarFile = (File) classpathFileObject;
            log("Adding a classpath dependency on " + jarFile,
                Project.MSG_DEBUG);
            dependencies.put(jarFile, jarFile);
        }
    }
}

private Object getClasspathFileObject(String dependency, AntClassLoader loader, 
        Hashtable classpathFileCache, Object nullFileMarker) throws IOException {
    
    Object classpathFileObject = classpathFileCache.get(dependency);
    if (classpathFileObject == null) {
        classpathFileObject = nullFileMarker;

        if (!dependency.startsWith("java.") && !dependency.startsWith("javax.")) {
            URL classURL = loader.getResource(dependency.replace('.', '/') + ".class");
            log("URL is " + classURL, Project.MSG_DEBUG);
            
            if (classURL != null) {
                classpathFileObject = extractFileFromURL(classURL);
            }
        } else {
            log("Ignoring base classlib dependency " + dependency, Project.MSG_DEBUG);
        }
        
        classpathFileCache.put(dependency, classpathFileObject);
    }
    
    return classpathFileObject;
}

private Object extractFileFromURL(URL classURL) throws IOException {
    if (classURL.getProtocol().equals("jar")) {
        String jarFilePath = classURL.getFile();
        int classMarker = jarFilePath.indexOf('!');
        jarFilePath = jarFilePath.substring(0, classMarker);
        
        if (jarFilePath.startsWith("file:")) {
            return new File(FileUtils.getFileUtils().fromURI(jarFilePath));
        } else {
            throw new IOException("Bizarre nested path in jar: protocol: " + jarFilePath);
        }
    } else if (classURL.getProtocol().equals("file")) {
        return new File(FileUtils.getFileUtils().fromURI(classURL.toExternalForm()));
    }
    
    return new Object(); // fallback case
}

private void saveDependencyCache(Hashtable dependencyMap) throws IOException {
    if (cache != null) {
        writeCachedDependencies(dependencyMap);
    }
}