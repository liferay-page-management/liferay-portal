/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.site.client.dto.v1_0;

import com.liferay.headless.admin.site.client.function.UnsafeSupplier;
import com.liferay.headless.admin.site.client.serdes.v1_0.StructuredDataSerDes;

import jakarta.annotation.Generated;

import java.io.Serializable;

import java.util.Objects;

/**
 * @author Rubén Pulido
 * @generated
 */
@Generated("")
public class StructuredData implements Cloneable, Serializable {

	public static StructuredData toDTO(String json) {
		return StructuredDataSerDes.toDTO(json);
	}

	public Boolean getEnabled() {
		return enabled;
	}

	public void setEnabled(Boolean enabled) {
		this.enabled = enabled;
	}

	public void setEnabled(
		UnsafeSupplier<Boolean, Exception> enabledUnsafeSupplier) {

		try {
			enabled = enabledUnsafeSupplier.get();
		}
		catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	protected Boolean enabled;

	public StructuredDataProperty[] getStructuredDataProperties() {
		return structuredDataProperties;
	}

	public void setStructuredDataProperties(
		StructuredDataProperty[] structuredDataProperties) {

		this.structuredDataProperties = structuredDataProperties;
	}

	public void setStructuredDataProperties(
		UnsafeSupplier<StructuredDataProperty[], Exception>
			structuredDataPropertiesUnsafeSupplier) {

		try {
			structuredDataProperties =
				structuredDataPropertiesUnsafeSupplier.get();
		}
		catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	protected StructuredDataProperty[] structuredDataProperties;

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public void setType(UnsafeSupplier<String, Exception> typeUnsafeSupplier) {
		try {
			type = typeUnsafeSupplier.get();
		}
		catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	protected String type;

	@Override
	public StructuredData clone() throws CloneNotSupportedException {
		return (StructuredData)super.clone();
	}

	@Override
	public boolean equals(Object object) {
		if (this == object) {
			return true;
		}

		if (!(object instanceof StructuredData)) {
			return false;
		}

		StructuredData structuredData = (StructuredData)object;

		return Objects.equals(toString(), structuredData.toString());
	}

	@Override
	public int hashCode() {
		String string = toString();

		return string.hashCode();
	}

	public String toString() {
		return StructuredDataSerDes.toJSON(this);
	}

}
// LIFERAY-REST-BUILDER-HASH:827863498