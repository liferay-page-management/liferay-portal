<%--
/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<p class="c-mb-4 text-secondary">
	<liferay-ui:message key="cdn-instance-purge-description" />
</p>

<clay:sheet-section>
	<h3 class="sheet-subtitle"><liferay-ui:message key="cache-tags" /></h3>

	<aui:input helpMessage="cdn-purge-cache-tags-help" label="cache-tags" name="cacheTags" type="textarea" />

	<clay:button
		displayType="secondary"
		label="purge-cache-tags"
		name="<%= liferayPortletResponse.getNamespace() + Constants.CMD %>"
		type="submit"
		value="cacheTags"
	/>
</clay:sheet-section>

<clay:sheet-section>
	<h3 class="sheet-subtitle"><liferay-ui:message key="everything" /></h3>

	<clay:button
		displayType="secondary"
		label="purge-all"
		name="<%= liferayPortletResponse.getNamespace() + Constants.CMD %>"
		type="submit"
		value="all"
	/>
</clay:sheet-section>