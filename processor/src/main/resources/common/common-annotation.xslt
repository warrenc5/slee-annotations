<?xml version="1.0" encoding="UTF-8"?>
<!--
  Shared annotation class-name parameters. Declared once here and
  included by aspect.xslt and the ann/*-jar-ann.xslt reverse-generation
  stylesheets, so the annotation package names live in a single place
  and generated sources can be retargeted at, e.g., the
  jakarta.annotation packages by overriding a parameter.
-->
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">

    <!-- Annotation class name parameters -->
    <xsl:param name="ANN_RESOURCE">jakarta.annotation.Resource</xsl:param>
    <xsl:param name="ANN_SBB">mobi.mofokom.javax.slee.annotation.Sbb</xsl:param>
    <xsl:param name="ANN_PROFILESPEC">mobi.mofokom.javax.slee.annotation.ProfileSpec</xsl:param>
    <xsl:param name="ANN_RESOURCEADAPTOR">mobi.mofokom.javax.slee.annotation.ResourceAdaptor</xsl:param>
    <xsl:param name="ANN_CHILDRELATION">mobi.mofokom.javax.slee.annotation.ChildRelation</xsl:param>
    <xsl:param name="ANN_CMPFIELD">mobi.mofokom.javax.slee.annotation.CMPField</xsl:param>
    <xsl:param name="ANN_EVENTHANDLER">mobi.mofokom.javax.slee.annotation.event.EventHandler</xsl:param>
    <xsl:param name="ANN_CONFIGPROPERTY">mobi.mofokom.javax.slee.annotation.ConfigProperty</xsl:param>
    <xsl:param name="ANN_ROLLBACK">mobi.mofokom.javax.slee.annotation.Rollback</xsl:param>
    <xsl:param name="ANN_RAISEALARM">mobi.mofokom.javax.slee.annotation.RaiseAlarm</xsl:param>
    <xsl:param name="ANN_CLEARALARM">mobi.mofokom.javax.slee.annotation.ClearAlarm</xsl:param>
    <xsl:param name="ANN_RESOURCEADAPTORTYPEBINDING">javax.slee.annotation.ResourceAdaptorTypeBinding</xsl:param>
    <xsl:param name="ANN_RESOURCEADAPTORTYPEREF">mobi.mofokom.javax.slee.annotation.ResourceAdaptorTypeRef</xsl:param>
    <xsl:param name="ANN_RESOURCEADAPTORTYPEREF_JAVAX">javax.slee.annotation.ResourceAdaptorTypeRef</xsl:param>
    <xsl:param name="ANN_LIBREF">mobi.mofokom.javax.slee.annotation.LibraryRef</xsl:param>
    <xsl:param name="ANN_EVENTTYPE">mobi.mofokom.javax.slee.annotation.event.EventType</xsl:param>
    <xsl:param name="ANN_SBBREF">mobi.mofokom.javax.slee.annotation.SbbRef</xsl:param>
    <xsl:param name="ANN_PROFILESPECREF">mobi.mofokom.javax.slee.annotation.ProfileSpecRef</xsl:param>
    <xsl:param name="ANN_RESOURCEADAPTORTYPE">mobi.mofokom.javax.slee.annotation.ResourceAdaptorType</xsl:param>

</xsl:stylesheet>