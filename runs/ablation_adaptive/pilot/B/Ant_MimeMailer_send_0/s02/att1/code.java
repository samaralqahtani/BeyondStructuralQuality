public void send() {
    try {
        Properties props = setupMailProperties();
        Session sesh = Session.getInstance(props, setupAuthenticator());
        MimeMessage msg = new MimeMessage(sesh);
        MimeMultipart attachments = new MimeMultipart();

        setupSender(msg);
        setupRecipients(msg);
        setupMessageCharset(msg);
        setupSubjectAndDate(msg);
        setupHeaders(msg);
        setupMessageBody(msg, attachments);
        setupAttachments(attachments);
        msg.setContent(attachments);

        sendEmail(sesh, msg);
    } catch (MessagingException | IOException e) {
        throw new BuildException(GENERIC_ERROR, e);
    }
}

private Properties setupMailProperties() {
    Properties props = new Properties();
    props.put("mail.smtp.host", host);
    props.put("mail.smtp.port", String.valueOf(port));

    if (SSL) {
        setupSSLProvider();
        props.put("mail.smtp.socketFactory.class", SSL_FACTORY);
        props.put("mail.smtp.socketFactory.fallback", "false");
        if (isPortExplicitlySpecified()) {
            props.put("mail.smtp.socketFactory.port", String.valueOf(port));
        }
    }
    if (user != null || password != null) {
        props.put("mail.smtp.auth", "true");
    }
    if (isStartTLSEnabled()) {
        props.put("mail.smtp.starttls.enable", "true");
    }
    return props;
}

private void setupSSLProvider() {
    try {
        Provider p = (Provider) Class.forName("com.sun.net.ssl.internal.ssl.Provider").newInstance();
        Security.addProvider(p);
    } catch (Exception e) {
        throw new BuildException("could not instantiate ssl security provider, check that you have JSSE in your classpath");
    }
}

private Authenticator setupAuthenticator() {
    return user != null || password != null ? new SimpleAuthenticator(user, password) : null;
}

private void setupSender(MimeMessage msg) throws MessagingException, UnsupportedEncodingException {
    if (from.getName() == null) {
        msg.setFrom(new InternetAddress(from.getAddress()));
    } else {
        msg.setFrom(new InternetAddress(from.getAddress(), from.getName()));
    }
}

private void setupRecipients(MimeMessage msg) throws MessagingException, UnsupportedEncodingException {
    msg.setReplyTo(internetAddresses(replyToList));
    msg.setRecipients(Message.RecipientType.TO, internetAddresses(toList));
    msg.setRecipients(Message.RecipientType.CC, internetAddresses(ccList));
    msg.setRecipients(Message.RecipientType.BCC, internetAddresses(bccList));
}

private void setupMessageCharset(MimeMessage msg) throws MessagingException {
    String charset = parseCharSetFromMimeType(message.getMimeType());
    if (charset == null) {
        charset = message.getCharset();
        if (charset == null) {
            charset = DEFAULT_CHARSET;
        }
    }
    message.setCharset(charset);
}

private void setupSubjectAndDate(MimeMessage msg) throws MessagingException, UnsupportedEncodingException {
    if (subject != null) {
        msg.setSubject(subject, message.getCharset());
    }
    msg.addHeader("Date", getDate());
}

private void setupHeaders(MimeMessage msg) throws MessagingException {
    if (headers != null) {
        for (Iterator iter = headers.iterator(); iter.hasNext();) {
            Header h = (Header) iter.next();
            msg.addHeader(h.getName(), h.getValue());
        }
    }
}

private void setupMessageBody(MimeMessage msg, MimeMultipart attachments) throws MessagingException, IOException {
    StringDataSource sds = new StringDataSource();
    sds.setContentType(message.getMimeType());
    sds.setCharset(message.getCharset());

    PrintStream out = new PrintStream(sds.getOutputStream());
    message.print(out);
    out.close();

    MimeBodyPart textbody = new MimeBodyPart();
    textbody.setDataHandler(new DataHandler(sds));
    attachments.addBodyPart(textbody);
}

private void setupAttachments(MimeMultipart attachments) throws MessagingException {
    Enumeration e = files.elements();
    while (e.hasMoreElements()) {
        File file = (File) e.nextElement();
        if (!file.exists() || !file.canRead()) {
            throw new BuildException("File \"" + file.getAbsolutePath() + "\" does not exist or is not readable.");
        }
        MimeBodyPart body = new MimeBodyPart();
        FileDataSource fileData = new FileDataSource(file);
        DataHandler fileDataHandler = new DataHandler(fileData);

        body.setDataHandler(fileDataHandler);
        body.setFileName(file.getName());
        attachments.addBodyPart(body);
    }
}

private void sendEmail(Session sesh, MimeMessage msg) throws MessagingException {
    try {
        Transport transport = sesh.getTransport(SSL ? "smtps" : "smtp");
        transport.connect(host, user, password);
        transport.sendMessage(msg, msg.getAllRecipients());
    } catch (SendFailedException sfe) {
        handleSendFailedException(sfe);
    }
}

private void handleSendFailedException(SendFailedException sfe) {
    if (!shouldIgnoreInvalidRecipients()) {
        throw new BuildException(GENERIC_ERROR, sfe);
    } else if (sfe.getValidSentAddresses() == null || sfe.getValidSentAddresses().length == 0) {
        throw new BuildException("Couldn't reach any recipient", sfe);
    } else {
        handleInvalidAddresses(sfe);
    }
}

private void handleInvalidAddresses(SendFailedException sfe) {
    Address[] invalid = sfe.getInvalidAddresses();
    if (invalid == null) {
        invalid = new Address[0];
    }
    for (Address address : invalid) {
        didntReach(address, "invalid", sfe);
    }
    Address[] validUnsent = sfe.getValidUnsentAddresses();
    if (validUnsent == null) {
        validUnsent = new Address[0];
    }
    for (Address address : validUnsent) {
        didntReach(address, "valid", sfe);
    }
}