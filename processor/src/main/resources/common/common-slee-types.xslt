<?xml version="1.0" encoding="UTF-8"?>
<!--
  Shared SLEE type class-name parameters. Declared once here and
  included by the aspect, descriptor and ann stylesheets, so the
  Java type names live in a single place and generated sources can
  be retargeted at, e.g., the jakarta.slee types by overriding a
  parameter.
-->
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">

    <!-- Type class name parameters -->
    <xsl:param name="TYPE_INITIALCONTEXT">javax.naming.InitialContext</xsl:param>
    <xsl:param name="TYPE_CONTEXT">javax.naming.Context</xsl:param>
    <xsl:param name="TYPE_CHILDRELATION">javax.slee.ChildRelation</xsl:param>
    <xsl:param name="TYPE_SBBCONTEXT">javax.slee.SbbContext</xsl:param>
    <xsl:param name="TYPE_RESOURCEADAPTORCONTEXT">javax.slee.resource.ResourceAdaptorContext</xsl:param>
    <xsl:param name="TYPE_PROFILECONTEXT">javax.slee.profile.ProfileContext</xsl:param>
    <xsl:param name="TYPE_ALARMFACILITY">javax.slee.facilities.AlarmFacility</xsl:param>
    <xsl:param name="TYPE_NULLACTIVITYCONTEXTINTERFACEFACTORY">javax.slee.nullactivity.NullActivityContextInterfaceFactory</xsl:param>
    <xsl:param name="TYPE_ACTIVITYCONTEXTNAMINGFACILITY">javax.slee.facilities.ActivityContextNamingFacility</xsl:param>
    <xsl:param name="TYPE_NULLACTIVITYFACTORY">javax.slee.nullactivity.NullActivityFactory</xsl:param>
    <xsl:param name="TYPE_PROFILEFACILITY">javax.slee.profile.ProfileFacility</xsl:param>
    <xsl:param name="TYPE_PROFILETABLEACTIVITYCONTEXTINTERFACEFACTORY">javax.slee.profile.ProfileTableActivityContextInterfaceFactory</xsl:param>
    <xsl:param name="TYPE_SERVICEACTIVITYCONTEXTINTERFACEFACTORY">javax.slee.serviceactivity.ServiceActivityContextInterfaceFactory</xsl:param>
    <xsl:param name="TYPE_SERVICEACTIVITYFACTORY">javax.slee.serviceactivity.ServiceActivityFactory</xsl:param>
    <xsl:param name="TYPE_TIMERFACILITY">javax.slee.facilities.TimerFacility</xsl:param>
    <xsl:param name="TYPE_TRACER">javax.slee.facilities.Tracer</xsl:param>
    <xsl:param name="TYPE_CONFIGPROPERTIES">javax.slee.resource.ConfigProperties</xsl:param>
    <xsl:param name="TYPE_SOMEEJBHOME">org.mobicents.slee.annotations.examples.ejb.SomeEJBHome</xsl:param>
    <xsl:param name="TYPE_SOMEEJBREMOTE">org.mobicents.slee.annotations.examples.ejb.SomeEJBRemote</xsl:param>
    <xsl:param name="TYPE_EXAMPLERESOURCEADAPTORSBBINTERFACE">org.mobicents.slee.annotations.examples.resource.ExampleResourceAdaptorSbbInterface</xsl:param>
    <xsl:param
        name="TYPE_EXAMPLEACTIVITYCONTEXTINTERFACEFACTORY"
    >org.mobicents.slee.annotations.examples.resource.ExampleActivityContextInterfaceFactory</xsl:param>
    <xsl:param name="TYPE_EXAMPLESBBLOCALOBJECT">org.mobicents.slee.annotations.examples.sbb.ExampleSbbLocalObject</xsl:param>
    <xsl:param name="TYPE_VOID">void</xsl:param>

</xsl:stylesheet>