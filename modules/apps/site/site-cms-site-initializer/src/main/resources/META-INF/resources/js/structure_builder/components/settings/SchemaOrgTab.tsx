/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Option, Picker} from '@clayui/core';
import ClayForm from '@clayui/form';
import ClayPanel from '@clayui/panel';
import {openConfirmModal} from '@liferay/layout-js-components-web';
import {useId} from 'frontend-js-components-web';
import React from 'react';

import {config} from '../../config';
import {useSelector, useStateDispatch} from '../../contexts/StateContext';
import selectStructure from '../../selectors/selectStructure';
import {getCompatibleMappings} from '../../utils/schemaOrgData';

const PICKER_MESSAGES = {
	itemDescribedby: Liferay.Language.get(
		'you-are-currently-on-a-text-element,-inside-of-a-list-box'
	),
	itemSelected: Liferay.Language.get('x-selected'),
	scrollToBottomAriaLabel: Liferay.Language.get('scroll-to-bottom'),
	scrollToTopAriaLabel: Liferay.Language.get('scroll-to-top'),
};

export default function SchemaOrgTab() {
	const dispatch = useStateDispatch();

	const structure = useSelector(selectStructure);

	const typeSelectId = useId();

	const {children, schemaOrgData} = structure;

	const types = config.schemaOrgTypes ?? [];

	const type = types.find(({name}) => name === schemaOrgData?.type);

	const onTypeChange = async (name: string) => {
		const nextType = types.find((type) => type.name === name);

		if (!nextType || nextType === type) {
			return;
		}

		const mappings = schemaOrgData?.mappings ?? {};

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
				<PropertyMappingPanel />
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

function PropertyMappingPanel() {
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
		/>
	);
}
