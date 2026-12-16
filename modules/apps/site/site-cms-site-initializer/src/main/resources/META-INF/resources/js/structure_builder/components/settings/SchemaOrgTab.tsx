/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Option, Picker} from '@clayui/core';
import ClayDropDown from '@clayui/drop-down';
import ClayForm from '@clayui/form';
import ClayList from '@clayui/list';
import ClayPanel from '@clayui/panel';
import {openConfirmModal} from '@liferay/layout-js-components-web';
import classNames from 'classnames';
import {useId} from 'frontend-js-components-web';
import React, {useState} from 'react';

import RequiredMark from '../../../common/components/forms/RequiredMark';
import getLocalizedValue from '../../../common/utils/getLocalizedValue';
import {config} from '../../config';
import {useSelector, useStateDispatch} from '../../contexts/StateContext';
import selectStructure from '../../selectors/selectStructure';
import {SchemaOrgTypeProperty} from '../../types/SchemaOrgType';
import {SchemaOrgData, SchemaOrgMapping} from '../../types/Structure';
import {Field} from '../../utils/field';
import getOwnFields from '../../utils/getOwnFields';
import {
	getCompatibleMappings,
	getValidMappings,
	isFieldCompatible,
} from '../../utils/schemaOrgData';

const OPTION_UNMAPPED = 'unmapped';

const PICKER_MESSAGES = {
	itemDescribedby: Liferay.Language.get(
		'you-are-currently-on-a-text-element,-inside-of-a-list-box'
	),
	itemSelected: Liferay.Language.get('x-selected'),
	scrollToBottomAriaLabel: Liferay.Language.get('scroll-to-bottom'),
	scrollToTopAriaLabel: Liferay.Language.get('scroll-to-top'),
};

const SYSTEM_PROPERTY_DESCRIPTIONS: Record<string, string> = {
	author: Liferay.Language.get(
		'this-value-is-generated-from-the-author-of-the-entry'
	),
	dateModified: Liferay.Language.get(
		'this-value-is-generated-from-the-last-modified-date'
	),
	datePublished: Liferay.Language.get(
		'this-value-is-generated-from-the-publish-date'
	),
	inLanguage: Liferay.Language.get(
		'this-value-is-generated-from-the-language-of-the-entry'
	),
	url: Liferay.Language.get(
		'this-value-is-generated-from-the-default-display-page'
	),
};

const MappingPickerTrigger = React.forwardRef<
	HTMLButtonElement,
	React.ButtonHTMLAttributes<HTMLButtonElement> & {showRequiredMark: boolean}
>(({children, showRequiredMark, ...otherProps}, ref) => (
	<button {...otherProps} ref={ref}>
		{children}

		{showRequiredMark ? <RequiredMark /> : null}
	</button>
));

export default function SchemaOrgTab() {
	const dispatch = useStateDispatch();

	const structure = useSelector(selectStructure);

	const typeSelectId = useId();

	const {children, schemaOrgData} = structure;

	const mappings = getValidMappings({
		children,
		mappings: schemaOrgData?.mappings ?? {},
	});

	const types = config.schemaOrgTypes ?? [];

	const type = types.find(({name}) => name === schemaOrgData?.type);

	const onTypeChange = async (name: string) => {
		const nextType = types.find((type) => type.name === name);

		if (!nextType || nextType === type) {
			return;
		}

		if (Object.keys(mappings).length) {
			const confirmed = await openConfirmModal({
				buttonLabel: Liferay.Language.get('change'),
				center: true,
				status: 'warning',
				text: Liferay.Language.get(
					'the-mappings-of-the-properties-that-also-exist-in-the-new-type-are-kept-and-the-rest-are-discarded'
				),
				title: Liferay.Language.get('change-type'),
			});

			if (!confirmed) {
				return;
			}
		}

		dispatch({
			schemaOrgData: {
				mappings: getCompatibleMappings({
					children,
					mappings,
					properties: nextType.properties,
				}),
				type: name,
			},
			type: 'set-schema-org-data',
		});
	};

	return (
		<div>
			<ClayForm.Group className="mb-4">
				<label htmlFor={typeSelectId}>
					{Liferay.Language.get('schema.org-type')}
				</label>

				<Picker
					id={typeSelectId}
					items={types}
					messages={PICKER_MESSAGES}
					onSelectionChange={(key: React.Key) =>
						onTypeChange(String(key))
					}
					placeholder={Liferay.Language.get('select-a-type')}
					selectedKey={type?.name ?? ''}
				>
					{({name}) => <Option key={name}>{name}</Option>}
				</Picker>
			</ClayForm.Group>

			{type ? (
				<PropertyMappingPanel
					fields={getOwnFields(children)}
					mappings={mappings}
					properties={type.properties}
					typeName={type.name}
				/>
			) : (
				<p className="text-secondary">
					{Liferay.Language.get(
						'no-markup-is-generated-until-a-type-is-chosen'
					)}
				</p>
			)}
		</div>
	);
}

function PropertyMappingPanel({
	fields,
	mappings,
	properties,
	typeName,
}: {
	fields: Field[];
	mappings: SchemaOrgData['mappings'];
	properties: SchemaOrgTypeProperty[];
	typeName: string;
}) {
	return (
		<ClayPanel
			collapsable
			defaultExpanded={true}
			displayTitle={
				<ClayPanel.Title className="panel-title text-secondary">
					{Liferay.Language.get('property-mapping')}
				</ClayPanel.Title>
			}
			displayType="unstyled"
			showCollapseIcon={true}
		>
			<ClayPanel.Body className="pt-3">
				<PropertyList
					fields={fields}
					key={typeName}
					mappings={mappings}
					properties={properties}
				/>
			</ClayPanel.Body>
		</ClayPanel>
	);
}

function PropertyList({
	fields,
	mappings,
	properties,
}: {
	fields: Field[];
	mappings: SchemaOrgData['mappings'];
	properties: SchemaOrgTypeProperty[];
}) {
	const sortedProperties = properties
		.filter((property) => !property.properties)
		.sort(
			(property1, property2) =>
				Number(Boolean(property2.required)) -
				Number(Boolean(property1.required))
		);

	return (
		<ClayList showQuickActionsOnHover={false}>
			{sortedProperties.map((property) =>
				property.system ? (
					<SystemProperty key={property.name} property={property} />
				) : (
					<PropertyMapping
						fields={fields}
						key={property.name}
						mapping={mappings[property.name]}
						property={property}
					/>
				)
			)}
		</ClayList>
	);
}

function PropertyMapping({
	fields,
	mapping,
	property,
}: {
	fields: Field[];
	mapping?: SchemaOrgMapping;
	property: SchemaOrgTypeProperty;
}) {
	const dispatch = useStateDispatch();

	const [touched, setTouched] = useState(false);

	const feedbackId = useId();
	const selectId = useId();

	const mappedFieldUuid = mapping?.fieldUuid;

	const compatibleFields = fields.filter(
		(field) =>
			field.uuid === mappedFieldUuid || isFieldCompatible(field, property)
	);

	const required = Boolean(property.required);

	const mappingRequired = required && !mapping && touched;

	const selectedKey = mappedFieldUuid ?? OPTION_UNMAPPED;

	return (
		<ClayList.Item className="align-items-center py-2" flex>
			<ClayList.ItemField expand>
				<ClayList.ItemTitle>
					<label className="mb-0" htmlFor={selectId}>
						<PropertyLabel
							name={property.name}
							required={required}
						/>
					</label>
				</ClayList.ItemTitle>
			</ClayList.ItemField>

			<ClayList.ItemField
				className={classNames('w-50', {
					'has-warning': mappingRequired,
				})}
			>
				<Picker
					UNSAFE_menuClassName="structure-builder__mapping-menu"
					aria-describedby={mappingRequired ? feedbackId : undefined}
					as={MappingPickerTrigger}
					className="structure-builder__mapping-picker"
					id={selectId}
					messages={PICKER_MESSAGES}
					onActiveChange={(active: boolean) => {
						if (!active) {
							setTouched(true);
						}
					}}
					onSelectionChange={(key: React.Key) => {
						if (key === selectedKey) {
							return;
						}

						const field = fields.find(({uuid}) => uuid === key);

						dispatch({
							mapping: field && {fieldUuid: field.uuid},
							propertyPath: property.name,
							type: 'set-schema-org-mapping',
						});
					}}
					selectedKey={selectedKey}
					showRequiredMark={compatibleFields.some(
						(field) =>
							field.uuid === mappedFieldUuid && field.required
					)}
				>
					<Option key={OPTION_UNMAPPED}>
						{`-- ${Liferay.Language.get('unmapped')} --`}
					</Option>

					{compatibleFields.length ? (
						<ClayDropDown.Group
							header={Liferay.Language.get('compatible-fields')}
						>
							{compatibleFields.map((field) => {
								const label = getLocalizedValue(field.label);

								return (
									<Option key={field.uuid} textValue={label}>
										{label}

										{field.required ? (
											<RequiredMark />
										) : null}
									</Option>
								);
							})}
						</ClayDropDown.Group>
					) : null}
				</Picker>

				{mappingRequired ? (
					<ClayForm.FeedbackGroup id={feedbackId}>
						<ClayForm.FeedbackItem>
							<ClayForm.FeedbackIndicator symbol="warning-full" />

							{Liferay.Language.get('mapping-required')}
						</ClayForm.FeedbackItem>
					</ClayForm.FeedbackGroup>
				) : null}
			</ClayList.ItemField>
		</ClayList.Item>
	);
}

function SystemProperty({property}: {property: SchemaOrgTypeProperty}) {
	return (
		<ClayList.Item className="align-items-center py-2" flex>
			<ClayList.ItemField expand>
				<ClayList.ItemTitle>
					<PropertyLabel name={property.name} required={false} />
				</ClayList.ItemTitle>
			</ClayList.ItemField>

			<ClayList.ItemField className="w-50">
				<ClayList.ItemText subtext>
					{SYSTEM_PROPERTY_DESCRIPTIONS[property.name] ??
						Liferay.Language.get(
							'this-value-is-generated-automatically'
						)}
				</ClayList.ItemText>
			</ClayList.ItemField>
		</ClayList.Item>
	);
}

function PropertyLabel({name, required}: {name: string; required: boolean}) {
	return (
		<>
			<span className="font-weight-semi-bold">{name}</span>

			{required ? <RequiredMark /> : null}
		</>
	);
}
