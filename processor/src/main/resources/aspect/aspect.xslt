<?xml version="1.0" encoding="UTF-8"?>
<!--
  Master aspect stylesheet: composes the shared parameter files and the
  per-category aspect stylesheets. Split apart by tools/split-aspect.py.
-->
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">

    <xsl:include href="resource:common/common-annotation.xslt"/>
    <xsl:include href="resource:common/common-slee-types.xslt"/>
    <xsl:include href="resource:common/common-ajc.xslt"/>
    <xsl:include href="resource:aspect/common-aspect.xslt"/>
    <xsl:include href="resource:aspect/sbb-aspect.xslt"/>
    <xsl:include href="resource:aspect/resource-aspect.xslt"/>
    <xsl:include href="resource:aspect/profile-aspect.xslt"/>
    <xsl:include href="resource:aspect/event-aspect.xslt"/>

</xsl:stylesheet>
