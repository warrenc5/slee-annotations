<?xml version="1.0" encoding="UTF-8"?>
<!--
  profile aspect templates.
  Split out of aspect/aspect.xslt by tools/split-aspect.py; included
  (once) by the master stylesheet aspect/aspect.xslt.
-->
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">

    <xsl:template name="profile-ann-profilespec" match="element[@kind='CLASS']/annotation[@name=$ANN_PROFILESPEC]">
        /*
        ProfileSpec
        */
        <xsl:value-of select="$TYPE_PROFILECONTEXT" /><xsl:text> </xsl:text>
        <xsl:value-of select="../@name" />
        <xsl:text>.__context;</xsl:text>
        <xsl:value-of select="$TYPE_INITIALCONTEXT" /><xsl:text> </xsl:text>
        <xsl:value-of select="../@name" />
        <xsl:text>.__iContext;</xsl:text>
        <xsl:value-of select="$TYPE_ALARMFACILITY" /><xsl:text> </xsl:text>
        <xsl:value-of select="../@name" />
        <xsl:text>.__alarmFacility;</xsl:text>
        <xsl:apply-templates select="." mode="method-intercept-pointcut">
            <xsl:with-param name="method-name" select="'setProfileContext'" />
            <xsl:with-param name="arg-type" select="$TYPE_PROFILECONTEXT" />
        </xsl:apply-templates>

        <xsl:variable name="enclosing" select="../@enclosing" />
        <xsl:apply-templates select="//methods[@enclosing = $enclosing]" mode="out" />
    </xsl:template>

</xsl:stylesheet>
