public void printElementDecl(PrintWriter out, Project p,
                             String name, Class element) {

    if (visited.containsKey(name)) {
        return;
    }
    visited.put(name, "");

    IntrospectionHelper ih = getIntrospectionHelper(p, element);
    if (ih == null) {
        return;
    }

    if (isReferenceClass(element)) {
        printReferenceElement(out, name);
        return;
    }

    ElementDefinition elementDef = createElementDefinition(ih);
    printElementDeclaration(out, name, elementDef);
    printAttributeList(out, name, ih);
    
    printNestedElements(out, p, ih, elementDef.getNestedElements());
}

private IntrospectionHelper getIntrospectionHelper(Project p, Class element) {
    try {
        return IntrospectionHelper.getHelper(p, element);
    } catch (Throwable t) {
        return null;
    }
}

private boolean isReferenceClass(Class element) {
    return org.apache.tools.ant.types.Reference.class.equals(element);
}

private void printReferenceElement(PrintWriter out, String name) {
    StringBuffer sb = new StringBuffer("<!ELEMENT ");
    sb.append(name).append(" EMPTY>").append(LINE_SEP);
    sb.append("<!ATTLIST ").append(name);
    sb.append(LINE_SEP).append("          id ID #IMPLIED");
    sb.append(LINE_SEP).append("          refid IDREF #IMPLIED");
    sb.append(">").append(LINE_SEP);
    out.println(sb);
}

private static class ElementDefinition {
    private final String elementContent;
    private final Vector<String> nestedElements;
    
    ElementDefinition(String content, Vector<String> elements) {
        this.elementContent = content;
        this.nestedElements = elements;
    }
    
    String getContent() { return elementContent; }
    Vector<String> getNestedElements() { return nestedElements; }
}

private ElementDefinition createElementDefinition(IntrospectionHelper ih) {
    Vector<String> nestedElements = new Vector<>();
    
    if (ih.supportsCharacters()) {
        nestedElements.addElement("#PCDATA");
    }

    if (TaskContainer.class.isAssignableFrom(ih.getElementClass())) {
        nestedElements.addElement(TASKS);
    }

    Enumeration e = ih.getNestedElements();
    while (e.hasMoreElements()) {
        nestedElements.addElement((String) e.nextElement());
    }

    String content = buildElementContent(nestedElements);
    return new ElementDefinition(content, nestedElements);
}

private String buildElementContent(Vector<String> elements) {
    if (elements.isEmpty()) {
        return "EMPTY";
    } else {
        StringBuilder content = new StringBuilder("(");
        final int count = elements.size();
        for (int i = 0; i < count; i++) {
            if (i != 0) {
                content.append(" | ");
            }
            content.append(elements.elementAt(i));
        }
        content.append(")");
        if (count > 1 || !elements.elementAt(0).equals("#PCDATA")) {
            content.append("*");
        }
        return content.toString();
    }
}

private void printElementDeclaration(PrintWriter out, String name, ElementDefinition elementDef) {
    StringBuffer sb = new StringBuffer("<!ELEMENT ");
    sb.append(name).append(" ").append(elementDef.getContent()).append(">");
    out.println(sb);
}

private void printAttributeList(PrintWriter out, String name, IntrospectionHelper ih) {
    StringBuffer sb = new StringBuffer("<!ATTLIST ");
    sb.append(name);
    sb.append(LINE_SEP).append("          id ID #IMPLIED");

    Enumeration e = ih.getAttributes();
    while (e.hasMoreElements()) {
        String attrName = (String) e.nextElement();
        if ("id".equals(attrName)) {
            continue;
        }

        sb.append(LINE_SEP).append("          ")
            .append(attrName).append(" ");
            
        Class type = ih.getAttributeType(attrName);
        sb.append(getAttributeTypeString(type)).append(" ");
        sb.append("#IMPLIED");
    }
    sb.append(">").append(LINE_SEP);
    out.println(sb);
}

private String getAttributeTypeString(Class type) {
    if (type.equals(java.lang.Boolean.class) || type.equals(java.lang.Boolean.TYPE)) {
        return BOOLEAN;
    } else if (Reference.class.isAssignableFrom(type)) {
        return "IDREF";
    } else if (EnumeratedAttribute.class.isAssignableFrom(type)) {
        return getEnumeratedAttributeType(type);
    } else if (isEnumClass(type)) {
        return getEnumTypeValues(type);
    } else {
        return "CDATA";
    }
}

private String getEnumeratedAttributeType(Class type) {
    try {
        EnumeratedAttribute ea = (EnumeratedAttribute) type.newInstance();
        String[] values = ea.getValues();
        if (values == null || values.length == 0 || !areNmtokens(values)) {
            return "CDATA";
        } else {
            return buildEnumerationString(values);
        }
    } catch (InstantiationException | IllegalAccessException e) {
        return "CDATA";
    }
}

private String getEnumTypeValues(Class type) {
    try {
        Object[] values = (Object[]) type.getMethod("values", (Class[]) null)
            .invoke(null, (Object[]) null);
        if (values.length == 0) {
            return "CDATA";
        } else {
            return buildEnumerationStringFromEnum(values, type);
        }
    } catch (Exception x) {
        return "CDATA";
    }
}

private String buildEnumerationString(String[] values) {
    StringBuilder sb = new StringBuilder("(");
    for (int i = 0; i < values.length; i++) {
        if (i != 0) {
            sb.append(" | ");
        }
        sb.append(values[i]);
    }
    sb.append(")");
    return sb.toString();
}

private String buildEnumerationStringFromEnum(Object[] values, Class type) throws Exception {
    StringBuilder sb = new StringBuilder("(");
    for (int i = 0; i < values.length; i++) {
        if (i != 0) {
            sb.append(" | ");
        }
        sb.append(type.getMethod("name", (Class[]) null)
                  .invoke(values[i], (Object[]) null));
    }
    sb.append(")");
    return sb.toString();
}

private boolean isEnumClass(Class type) {
    return type.getSuperclass() != null 
           && type.getSuperclass().getName().equals("java.lang.Enum");
}

private void printNestedElements(PrintWriter out, Project p, IntrospectionHelper ih, 
                                Vector<String> nestedElements) {
    final int count = nestedElements.size();
    for (int i = 0; i < count; i++) {
        String nestedName = nestedElements.elementAt(i);
        if (!"#PCDATA".equals(nestedName)
            && !TASKS.equals(nestedName)
            && !TYPES.equals(nestedName)) {
            printElementDecl(out, p, nestedName, ih.getElementType(nestedName));
        }
    }
}