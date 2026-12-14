<?xml version="1.0" encoding="UTF-8"?>
<!--
  Shared AspectJ pointcut placeholder parameters. The _ajc_pc_* marker
  values are substituted into pointcut templates by the aspect
  transformation and then replaced by the ajc build step, so they must
  not collide with generated source text. Declared once here and
  included wherever the pointcut templates live.
-->
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">

    <xsl:param name="AJC_PC">_ajc_pc_</xsl:param>
    <xsl:param name="AJC_PC_FIELD_JNDI">_ajc_pc_jndi_</xsl:param>
    <xsl:param name="AJC_PC_GET">_ajc_pc_get_</xsl:param>
    <xsl:param name="AJC_PC_SET">_ajc_pc_set_</xsl:param>
    <xsl:param name="AJC_PC_METHOD">_ajc_pc_method_</xsl:param>

</xsl:stylesheet>