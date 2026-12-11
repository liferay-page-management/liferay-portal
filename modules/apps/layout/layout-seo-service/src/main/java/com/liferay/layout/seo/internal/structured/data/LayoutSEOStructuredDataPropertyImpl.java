/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.internal.structured.data;

import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataProperty;

import java.util.List;

/**
 * @author Mikel Lorza
 */
public class LayoutSEOStructuredDataPropertyImpl
	implements LayoutSEOStructuredDataProperty {

	public LayoutSEOStructuredDataPropertyImpl(
		List<String> fieldTypes,
		List<LayoutSEOStructuredDataProperty> layoutSEOStructuredDataProperties,
		String name, boolean required, boolean system, String type) {

		_fieldTypes = fieldTypes;
		_layoutSEOStructuredDataProperties = layoutSEOStructuredDataProperties;
		_name = name;
		_required = required;
		_system = system;
		_type = type;
	}

	@Override
	public List<String> getFieldTypes() {
		return _fieldTypes;
	}

	@Override
	public List<LayoutSEOStructuredDataProperty>
		getLayoutSEOStructuredDataProperties() {

		return _layoutSEOStructuredDataProperties;
	}

	@Override
	public String getName() {
		return _name;
	}

	@Override
	public String getType() {
		return _type;
	}

	@Override
	public boolean isRequired() {
		return _required;
	}

	@Override
	public boolean isSystem() {
		return _system;
	}

	private final List<String> _fieldTypes;
	private final List<LayoutSEOStructuredDataProperty>
		_layoutSEOStructuredDataProperties;
	private final String _name;
	private final boolean _required;
	private final boolean _system;
	private final String _type;

}